package tn.esprit.tresorerie.Services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import tn.esprit.tresorerie.Repository.CashMovementRepository;
import tn.esprit.tresorerie.client.CompanyClient;
import tn.esprit.tresorerie.dto.CashMovementRequest;
import tn.esprit.tresorerie.dto.CompanyResponse;
import tn.esprit.tresorerie.dto.event.InvoiceCreatedEvent;
import tn.esprit.tresorerie.dto.event.PaymentRecordedEvent;
import tn.esprit.tresorerie.entity.CashMovement;
import tn.esprit.tresorerie.entity.MovementStatus;
import tn.esprit.tresorerie.entity.MovementType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CashMovementServicePaymentTest {

    private static final LocalDate DUE = LocalDate.of(2027, 1, 25);
    private static final LocalDate PAID_ON = LocalDate.of(2026, 12, 26);

    private final UUID companyId = UUID.randomUUID();
    private final UUID invoiceId = UUID.randomUUID();
    private final List<CashMovement> table = new ArrayList<>();   // base simulée
    private CashMovementService service;

    @BeforeEach
    void setUp() {
        CashMovementRepository repository = mock(CashMovementRepository.class);
        when(repository.save(any())).thenAnswer(call -> {
            CashMovement movement = call.getArgument(0);
            if (!table.contains(movement)) {
                table.add(movement);
            }
            return movement;
        });
        when(repository.findByCompanyId(companyId)).thenReturn(table);
        when(repository.findBySourceId(any())).thenAnswer(call -> table.stream()
                .filter(m -> call.getArgument(0).equals(m.getSourceId())).findFirst());
        when(repository.existsBySourceId(any())).thenAnswer(call -> table.stream()
                .anyMatch(m -> call.getArgument(0).equals(m.getSourceId())));
        CompanyClient companyClient = mock(CompanyClient.class);
        when(companyClient.getCompany(companyId)).thenReturn(new CompanyResponse(
                companyId, "company", "1", new BigDecimal("10000"), "TND", Instant.now()));
        service = new CashMovementService(repository, companyClient, mock(ApplicationEventPublisher.class));
    }

    @Test
    void partialPaymentAddsRealizedMovementAndReducesExpectedOne() {
        service.createFromInvoice(invoice("CUSTOMER"));
        service.applyPayment(payment("CUSTOMER", "400", "790"));

        assertEquals(2, table.size());
        assertMovement(table.get(0), MovementStatus.EXPECTED, "790", DUE);
        assertMovement(table.get(1), MovementStatus.REALIZED, "400", PAID_ON);
    }

    @Test
    void fullPaymentTurnsExpectedMovementIntoRealized() {
        service.createFromInvoice(invoice("SUPPLIER"));
        service.applyPayment(payment("SUPPLIER", "1190", "0"));

        assertEquals(1, table.size());
        assertMovement(table.get(0), MovementStatus.REALIZED, "1190", PAID_ON);
        assertEquals(MovementType.OUTFLOW, table.get(0).getType());
    }

    @Test
    void twoPaymentsLeaveOnlyRealizedMovements() {
        service.createFromInvoice(invoice("CUSTOMER"));
        service.applyPayment(payment("CUSTOMER", "400", "790"));
        service.applyPayment(payment("CUSTOMER", "790", "0"));

        assertEquals(2, table.size());
        assertMovement(table.get(0), MovementStatus.REALIZED, "790", PAID_ON);
        assertMovement(table.get(1), MovementStatus.REALIZED, "400", PAID_ON);
    }

    @Test
    void redeliveredMessagesAreIgnored() {
        InvoiceCreatedEvent invoice = invoice("CUSTOMER");
        PaymentRecordedEvent partial = payment("CUSTOMER", "400", "790");
        PaymentRecordedEvent last = payment("CUSTOMER", "790", "0");
        service.createFromInvoice(invoice);
        service.applyPayment(partial);
        service.applyPayment(partial);
        service.applyPayment(last);
        service.applyPayment(last);
        service.applyPayment(partial);
        service.createFromInvoice(invoice);

        assertEquals(2, table.size());
        assertMovement(table.get(0), MovementStatus.REALIZED, "790", PAID_ON);
        assertMovement(table.get(1), MovementStatus.REALIZED, "400", PAID_ON);
    }

    @Test
    void paymentReceivedBeforeInvoiceGivesTheSameResult() {
        service.applyPayment(payment("CUSTOMER", "400", "790"));
        service.createFromInvoice(invoice("CUSTOMER"));

        assertEquals(2, table.size());
        assertMovement(table.get(0), MovementStatus.REALIZED, "400", PAID_ON);
        assertMovement(table.get(1), MovementStatus.EXPECTED, "790", DUE);
    }

    @Test
    void manualRealizedMovementCannotHaveFutureDate() {
        assertThrows(IllegalArgumentException.class, () ->
                service.create(manualMovement(MovementStatus.REALIZED, LocalDate.now().plusDays(1))));
    }

    @Test
    void manualExpectedMovementCannotHavePastDate() {
        assertThrows(IllegalArgumentException.class, () ->
                service.create(manualMovement(MovementStatus.EXPECTED, LocalDate.now().minusDays(1))));
    }

    @Test
    void overdueInvoiceMovementIsStillAccepted() {
        InvoiceCreatedEvent overdueInvoice = new InvoiceCreatedEvent(
                UUID.randomUUID(), "InvoiceCreated", Instant.now(), companyId, invoiceId, "FAC-1",
                "CUSTOMER", new BigDecimal("1190"), LocalDate.now().minusDays(1));

        service.createFromInvoice(overdueInvoice);

        assertEquals(1, table.size());
        assertMovement(table.get(0), MovementStatus.EXPECTED, "1190", LocalDate.now().minusDays(1));
    }

    private void assertMovement(CashMovement m, MovementStatus status, String amount, LocalDate date) {
        assertEquals(status, m.getStatus());
        assertEquals(new BigDecimal(amount), m.getAmount());
        assertEquals(date, m.getDate());
    }

    private CashMovementRequest manualMovement(MovementStatus status, LocalDate date) {
        return new CashMovementRequest(companyId, MovementType.INFLOW, BigDecimal.valueOf(100), date, status);
    }

    private InvoiceCreatedEvent invoice(String type) {
        return new InvoiceCreatedEvent(UUID.randomUUID(), "InvoiceCreated", Instant.now(),
                companyId, invoiceId, "FAC-1", type, new BigDecimal("1190"), DUE);
    }

    private PaymentRecordedEvent payment(String type, String amount, String remaining) {
        return new PaymentRecordedEvent(UUID.randomUUID(), "PaymentRecorded", Instant.now(),
                companyId, invoiceId, type, new BigDecimal(amount), PAID_ON, DUE,
                new BigDecimal(remaining), "0".equals(remaining) ? "PAID" : "PARTIALLY_PAID");
    }
}
