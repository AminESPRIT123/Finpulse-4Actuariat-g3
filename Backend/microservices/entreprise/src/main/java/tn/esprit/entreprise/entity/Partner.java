package tn.esprit.entreprise.entity;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "partners")
public class Partner {

    public enum Type {
        CLIENT, SUPPLIER
    }

    public enum Status {
        ACTIVE, INACTIVE
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID companyId;

    @Column(nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Type type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.ACTIVE;

    protected Partner() {
    }

    public Partner(UUID companyId, String name, Type type) {
        this.companyId = companyId;
        this.name = name.strip();
        this.type = type;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public String getName() {
        return name;
    }

    public Type getType() {
        return type;
    }

    public Status getStatus() {
        return status;
    }
}