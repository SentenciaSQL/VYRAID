package com.sentencia.sql.hub.games;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "games")
public class Game {

    public enum Status {
        ACTIVE, REQUIRES_CREDENTIALS, REQUIRES_APPROVAL, PLANNED, UNAVAILABLE
    }

    @Id
    private String id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String slug;

    private String publisher;

    @Column(nullable = false)
    private String provider;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private Status status;

    @Column(name = "status_reason")
    private String statusReason;

    @Column(name = "documentation_url")
    private String documentationUrl;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private List<String> capabilities = List.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private List<String> platforms = List.of();

    @Column(name = "icon_key")
    private String iconKey;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getSlug() {
        return slug;
    }

    public String getPublisher() {
        return publisher;
    }

    public String getProvider() {
        return provider;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public String getStatusReason() {
        return statusReason;
    }

    public String getDocumentationUrl() {
        return documentationUrl;
    }

    public List<String> getCapabilities() {
        return capabilities;
    }

    public List<String> getPlatforms() {
        return platforms;
    }

    public String getIconKey() {
        return iconKey;
    }
}
