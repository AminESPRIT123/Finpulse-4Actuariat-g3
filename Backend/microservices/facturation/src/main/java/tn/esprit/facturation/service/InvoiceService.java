package tn.esprit.facturation.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.facturation.client.EntrepriseClient;
import tn.esprit.facturation.client.PartnerDto;
import tn.esprit.facturation.dto.InvoiceRequest;
import tn.esprit.facturation.dto.InvoiceResponse;
import tn.esprit.facturation.dto.PaymentRequest;
import tn.esprit.facturation.dto.event.InvoiceCreatedEvent;
import tn.esprit.facturation.dto.event.PaymentRecordedEvent;
import tn.esprit.facturation.entity.Invoice;
import tn.esprit.facturation.entity.InvoiceStatus;
import tn.esprit.facturation.exception.BadRequestException;
import tn.esprit.facturation.exception.BusinessException;
import tn.esprit.facturation.exception.ResourceNotFoundException;
import tn.esprit.facturation.mapper.InvoiceMapper;
import tn.esprit.facturation.producer.InvoiceProducer;
import tn.esprit.facturation.repository.InvoiceRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class InvoiceService {

    private final InvoiceRepository repository;
    private final EntrepriseClient entrepriseClient;   // S1 : appel synchrone vers MS1
    private final InvoiceProducer invoiceProducer;     // A1 : publication asynchrone vers MS3 (RabbitMQ)
    private final InvoiceReferenceGenerator referenceGenerator;   // préfixe lu dans le Config Server

    public InvoiceService(InvoiceRepository repository, EntrepriseClient entrepriseClient,
                          InvoiceProducer invoiceProducer, InvoiceReferenceGenerator referenceGenerator) {
        this.repository = repository;
        this.entrepriseClient = entrepriseClient;
        this.invoiceProducer = invoiceProducer;
        this.referenceGenerator = referenceGenerator;
    }

    // CREATE
    public InvoiceResponse create(InvoiceRequest request) {
        // 1. Vérifications (dates + partenaire auprès de MS1)
        checkDates(request);
        PartnerDto partner = validatePartner(request);   // 404 / 503 si MS1 refuse ou est en panne

        // 2. Création et mapping de l'entité
        Invoice invoice = new Invoice();
        invoice.setReference(referenceGenerator.next());
        InvoiceMapper.updateEntity(invoice, request, partner.name());

        // 3. Sauvegarde en MySQL (brouillon : rien n'est publié avant l'émission, voir issue())
        return InvoiceMapper.toResponse(repository.save(invoice));
    }

    // READ (toutes)
    @Transactional(readOnly = true)
    public List<InvoiceResponse> findAll() {
        return repository.findAll().stream().map(InvoiceMapper::toResponse).toList();
    }

    // READ (une)
    @Transactional(readOnly = true)
    public InvoiceResponse findById(UUID id) {
        return InvoiceMapper.toResponse(get(id));
    }

    // UPDATE (seulement si brouillon)
    public InvoiceResponse update(UUID id, InvoiceRequest request) {
        Invoice invoice = get(id);
        if (!invoice.isDraft()) {
            throw new BusinessException("Facture déjà émise : modification impossible");
        }
        checkDates(request);
        PartnerDto partner = validatePartner(request);
        InvoiceMapper.updateEntity(invoice, request, partner.name());
        return InvoiceMapper.toResponse(repository.saveAndFlush(invoice));
    }

    // DELETE (seulement si brouillon)
    public void delete(UUID id) {
        Invoice invoice = get(id);
        if (!invoice.isDraft()) {
            throw new BusinessException("Facture déjà émise : suppression impossible");
        }
        repository.delete(invoice);
    }

    // ÉMISSION : brouillon -> PENDING (la facture n'est plus modifiable et peut être réglée).
    // C'est ici que MS3 est prévenu : un brouillon peut encore être modifié ou supprimé.
    public InvoiceResponse issue(UUID id) {
        Invoice invoice = get(id);
        if (!invoice.isDraft()) {
            throw new BusinessException("Facture " + invoice.getReference() + " déjà émise");
        }
        invoice.issue();
        Invoice saved = repository.saveAndFlush(invoice);

        // Publication asynchrone dans RabbitMQ (consommée par MS3 Trésorerie)
        invoiceProducer.envoyerFactureCreee(InvoiceCreatedEvent.from(saved));

        return InvoiceMapper.toResponse(saved);
    }

    // RÈGLEMENT : met à jour le montant payé et le statut, puis publie PaymentRecorded (MS3)
    public InvoiceResponse recordPayment(UUID id, PaymentRequest request) {
        Invoice invoice = get(id);

        // 1. Règles métier
        if (invoice.isDraft()) {
            throw new BusinessException("Facture " + invoice.getReference() + " non émise : règlement impossible");
        }
        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new BusinessException("Facture " + invoice.getReference() + " déjà soldée");
        }
        if (request.amount().compareTo(invoice.remainingAmount()) > 0) {
            throw new BadRequestException("Le montant (" + request.amount()
                    + ") dépasse le reste à payer (" + invoice.remainingAmount() + ")");
        }
        if (request.paymentDate().isBefore(invoice.getIssueDate())) {
            throw new BadRequestException("paymentDate doit être postérieure ou égale à la date d'émission");
        }
        if (request.paymentDate().isAfter(LocalDate.now())) {
            throw new BadRequestException("paymentDate ne peut pas être dans le futur");
        }

        // 2. Mise à jour de la facture (paidAmount + statut PARTIALLY_PAID ou PAID)
        invoice.addPayment(InvoiceMapper.toEntity(request));
        Invoice saved = repository.saveAndFlush(invoice);

        // 3. Publication asynchrone dans RabbitMQ (consommée par MS3 Trésorerie)
        invoiceProducer.envoyerPaiementEnregistre(
                PaymentRecordedEvent.from(saved, request.amount(), request.paymentDate()));

        return InvoiceMapper.toResponse(saved);
    }

    // S4 (fournisseur pour MS4 Risques) : factures émises, non soldées, dont l'échéance est dépassée
    @Transactional(readOnly = true)
    public List<InvoiceResponse> findOverdue(UUID companyId) {
        return repository.findByCompanyIdAndStatusInAndDueDateBefore(companyId,
                        List.of(InvoiceStatus.PENDING, InvoiceStatus.PARTIALLY_PAID, InvoiceStatus.OVERDUE),
                        LocalDate.now())
                .stream().map(InvoiceMapper::toResponse).toList();
    }

    // ---- outils ----
    private Invoice get(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Facture " + id + " introuvable"));
    }

    /** S1 : valide le partenaire auprès de MS1 avant d'enregistrer la facture */
    private PartnerDto validatePartner(InvoiceRequest request) {
        PartnerDto partner = entrepriseClient.getPartner(request.partnerId());
        if (!request.companyId().equals(partner.companyId())) {
            throw new BadRequestException("Ce partenaire n'appartient pas à l'entreprise " + request.companyId());
        }
        if ("INACTIVE".equals(partner.status())) {
            throw new BusinessException("Partenaire " + partner.name() + " inactif : facturation impossible");
        }
        return partner;
    }

    private void checkDates(InvoiceRequest request) {
        if (request.dueDate().isBefore(request.issueDate())) {
            throw new BadRequestException("dueDate doit être postérieure ou égale à issueDate");
        }
    }
}
