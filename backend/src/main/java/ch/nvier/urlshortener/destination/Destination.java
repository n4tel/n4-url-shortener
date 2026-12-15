package ch.nvier.urlshortener.destination;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name="destination")
public class Destination {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false, length = 255)
    private String name;

    @Column(nullable = false, columnDefinition = "text")
    private String url;

    @Column(name = "deleted_at")
    private java.time.OffsetDateTime deletedAt;

    protected Destination() {
    }

    public Destination(String name, String url) {
        this.name = name;
        this.url = url;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getUrl() {
        return url;
    }

    public java.time.OffsetDateTime getDeletedAt() {
        return deletedAt;
    }
}
