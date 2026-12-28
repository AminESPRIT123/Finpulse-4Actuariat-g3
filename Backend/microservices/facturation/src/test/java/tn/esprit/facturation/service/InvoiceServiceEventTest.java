package tn.esprit.facturation.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tn.esprit.facturation.client.EntrepriseClient;
import tn.esprit.facturation.client.PartnerDto;
import tn.esprit.facturation.dto.InvoiceLineRequest;
import tn.esprit.facturation.dto.InvoiceRequest;
import tn.esprit.facturation.dto.PaymentRequest;
import tn.esprit.facturation.dto.event.InvoiceCreatedEvent;
import tn.esprit.facturation.dto.event.PaymentRecordedEvent;
import tn.esprit.facturation.entity.Invoice;
import tn.esprit.facturation.entity.InvoiceType;
import tn.esprit.facturation.entity.PaymentMethod;
import tn.esprit.facturation.exception.BusinessException;
import tn.esprit.facturation.producer.InvoiceProducer;
import tn.esprit.facturation.repository.InvoiceRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Quand Facturation prévient-elle Trésorerie ? À l'émission et au règlement, jamais pour un brouillon. */
class InvoiceServiceEventTest {

    private final UUID companyId = UUID.randomUUID();
    private final UUID partnerId = UUID.randomUUID();
    private final UUID invoiceId = UUID.randomUUID();
    private final LocalDate today = LocalDate.now();

    private final InvoiceProducer producer = mock(InvoiceProducer.class);
    private Invoice stored;   // base simulée
    private InvoiceService service;

    @BeforeEach
    void setUp() {
        EntrepriseClient client = mock(EntrepriseClient.class);
        when(client.getPartner(partnerId))
                .thenReturn(new PartnerDto(partnerId, companyId, "CLIENT", "Client company", "ACTIVE"));
        InvoiceRepository repository = mock(InvoiceRepository.class);
        when(repository.save(any())).thenAnswer(call -> stored = call.getArgument(0));
        when(repository.saveAndFlush(any())).thenAnswer(call -> stored = call.getArgument(0));
        when(repository.findById(invoiceId)).thenAnswer(call -> Optional.ofNullable(stored));
        service = new InvoiceService(repository, client, producer, new InvoiceReferenceGenerator("FAC-"));
    }

    @Test
    void draftIsNeverPublished() {
        service.create(request(today.plusDays(30)));
        service.update(invoiceId, request(today.plusDays(60)));
        service.delete(invoiceId);

        verifyNoInteractions(producer);
    }

    @Test
    void issuePublishesTheFinalValuesOnce() {
        service.create(request(today.plusDays(30)));
        service.update(invoiceId, request(today.plusDays(60)));
        service.issue(invoiceId);
        assertThrows(BusinessException.class, () -> service.issue(invoiceId));

        ArgumentCaptor<InvoiceCreatedEvent> event = ArgumentCaptor.forClass(InvoiceCreatedEvent.class);
        verify(producer, times(1)).envoyerFactureCreee(event.capture());
        assertEquals(today.plusDays(60), event.getValue().dueDate());
        assertEquals(0, new BigDecimal("1190").compareTo(event.getValue().amount()));
    }

    @Test
    void paymentCarriesDueDateAndRemainingAmount() {
        service.create(request(today.plusDays(30)));
        service.issue(invoiceId);
        service.recordPayment(invoiceId,
                new PaymentRequest(new BigDecimal("400"), today, PaymentMethod.TRANSFER, null));

        ArgumentCaptor<PaymentRecordedEvent> event = ArgumentCaptor.forClass(PaymentRecordedEvent.class);
        verify(producer).envoyerPaiementEnregistre(event.capture());
        assertEquals(today.plusDays(30), event.getValue().dueDate());
        assertEquals(0, new BigDecimal("790").compareTo(event.getValue().remainingAmount()));
    }

    private InvoiceRequest request(LocalDate dueDate) {
        return new InvoiceRequest(companyId, partnerId, InvoiceType.CUSTOMER, today, dueDate,
                List.of(new InvoiceLineRequest("Conseil", 1,
                        new BigDecimal("1000"), new BigDecimal("19"))));
    }
}
