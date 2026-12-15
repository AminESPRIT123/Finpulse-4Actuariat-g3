package tn.esprit.facturation.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.facturation.entity.Invoice;
import tn.esprit.facturation.entity.InvoiceStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {
    List<Invoice> findByCompanyId(UUID companyId);
    List<Invoice> findByCompanyIdAndStatus(UUID companyId, InvoiceStatus status);

    // S4 : factures d'une entreprise dont le statut est dans la liste et l'échéance avant la date donnée
    List<Invoice> findByCompanyIdAndStatusInAndDueDateBefore(UUID companyId, List<InvoiceStatus> statuses,
                                                             LocalDate date);
}