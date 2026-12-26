
package tn.esprit.entreprise.entity;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "partners")
public class Partner {

    public enum Type {
        CLIENT,
        SUPPLIER
    }

    public enum Status {
        ACTIVE,
        INACTIVE
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID companyId;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 150)
    private String email;

    @Column(length = 30)
    private String phone;

    @Column(length = 100)
    private String city;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Type type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.ACTIVE;

    protected Partner() {
    }

    public Partner(UUID companyId, String name, Type type) {
        this(companyId, name, null, null, null, type);
    }

    public Partner(
            UUID companyId,
            String name,
            String email,
            String phone,
            String city,
            Type type) {

        this.companyId = companyId;
        this.name = name.strip();
        this.email = normalize(email);
        this.phone = normalize(phone);
        this.city = normalize(city);
        this.type = type;
    }

    public void update(
            String name,
            String email,
            String phone,
            String city,
            Type type,
            Status status) {

        this.name = name.strip();
        this.email = normalize(email);
        this.phone = normalize(phone);
        this.city = normalize(city);
        this.type = type;
        this.status = status;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.strip();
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

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getCity() {
        return city;
    }

    public Type getType() {
        return type;
    }

    public Status getStatus() {
        return status;
    }
}
