package ch.nvier.urlshortener.link;

import java.time.OffsetDateTime;

import ch.nvier.urlshortener.destination.Destination;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name="link")
public class Link {
     @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String code;

    @Column(nullable = false, columnDefinition = "text")
    private String label;

    @Column(nullable = false)
    private boolean printed;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "destination_id", nullable = false)
    private Destination destination;

    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;

    protected Link() {
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    public boolean isPrinted() {
        return printed;
    }

    public Destination getDestination() {
        return destination;
    }

    public OffsetDateTime getDeletedAt() {
        return deletedAt;
    }
}
