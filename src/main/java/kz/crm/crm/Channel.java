package kz.crm.crm;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

@Entity
@Table(name = "channel",
        uniqueConstraints = @UniqueConstraint(columnNames = {"type", "external_id"}))
public class Channel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(optional = false)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @Column(nullable = false)
    private String type = "TELEGRAM";

    @Column(name = "external_id", nullable = false)
    private String externalId;

    private String title;

    @JsonIgnore
    @Column(name = "token_encrypted", nullable = false, length = 1000)
    private String tokenEncrypted;

    private boolean active = true;

    @Column(name = "next_offset", nullable = false)
    private long nextOffset = 0;

    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime lastOkAt;

    @Column(length = 300)
    private String lastError;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Company getCompany() { return company; }
    public void setCompany(Company company) { this.company = company; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getExternalId() { return externalId; }
    public void setExternalId(String externalId) { this.externalId = externalId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getTokenEncrypted() { return tokenEncrypted; }
    public void setTokenEncrypted(String tokenEncrypted) { this.tokenEncrypted = tokenEncrypted; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public long getNextOffset() { return nextOffset; }
    public void setNextOffset(long nextOffset) { this.nextOffset = nextOffset; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getLastOkAt() { return lastOkAt; }
    public void setLastOkAt(LocalDateTime lastOkAt) { this.lastOkAt = lastOkAt; }

    public String getLastError() { return lastError; }
    public void setLastError(String lastError) { this.lastError = lastError; }
}