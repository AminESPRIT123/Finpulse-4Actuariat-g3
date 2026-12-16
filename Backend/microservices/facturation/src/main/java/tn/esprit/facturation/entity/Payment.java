package tn.esprit.facturation.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Règlement (total ou partiel) d'une facture émise.
 * Composition : un règlement n'existe pas sans sa facture (clé étrangère interne à facturation_db).
 */
@Entity
@Table(name = "payment")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_id", nullable = false)
    private Invoice invoice;

    @Column(nullable = false, precision = 15, scale = 3)   // TND : 3 décimales (millimes)
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDate paymentDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentMethod method;

    // N° de chèque, référence de virement... (facultatif)
    @Column(length = 60)
    private String reference;

    protected Payment() { }   // exigé par JPA

    public Payment(BigDecimal amount, LocalDate paymentDate, PaymentMethod method, String reference) {
        this.amount = amount;
        this.paymentDate = paymentDate;
        this.method = method;
        this.reference = reference;
    }

    void setInvoice(Invoice invoice) { this.invoice = invoice; }

    public UUID getId() { return id; }
    public BigDecimal getAmount() { return amount; }
    public LocalDate getPaymentDate() { return paymentDate; }
    public PaymentMethod getMethod() { return method; }
    public String getReference() { return reference; }
}
