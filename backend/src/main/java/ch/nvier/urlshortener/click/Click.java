package ch.nvier.urlshortener.click;

import java.time.OffsetDateTime;

import ch.nvier.urlshortener.destination.Destination;
import ch.nvier.urlshortener.link.Link;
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
@Table(name="click")
public class Click {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "clicked_at", nullable = false)
    private OffsetDateTime clickedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "link_id", nullable = false)
    private Link link;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "destination_id", nullable = false)
    private Destination destination;

    @Column(name = "device_class", nullable = false, length = 16)
    private String deviceClass;

    protected Click() {
    }

    public Click(
            OffsetDateTime clickedAt,
            Link link,
            Destination destination,
            String deviceClass
    ) {
        this.clickedAt = clickedAt;
        this.link = link;
        this.destination = destination;
        this.deviceClass = deviceClass;
    }

    public Long getId() {
        return id;
    }

    public OffsetDateTime getClickedAt() {
        return clickedAt;
    }

    public Link getLink() {
        return link;
    }

    public Destination getDestination() {
        return destination;
    }

    public String getDeviceClass() {
        return deviceClass;
    }
}
