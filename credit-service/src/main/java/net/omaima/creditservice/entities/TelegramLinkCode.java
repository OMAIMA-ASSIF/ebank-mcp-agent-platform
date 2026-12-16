package net.omaima.creditservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "telegram_link_codes")
public class TelegramLinkCode {

    @Id
    @Column(name = "code_hash", nullable = false, updatable = false, length = 64)
    private String codeHash;

    @Column(name = "client_subject", nullable = false, updatable = false, length = 255)
    private String clientSubject;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false, updatable = false)
    private Instant expiresAt;

    protected TelegramLinkCode() {
    }

    public TelegramLinkCode(String codeHash, String clientSubject, Instant createdAt, Instant expiresAt) {
        this.codeHash = codeHash;
        this.clientSubject = clientSubject;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    public String getCodeHash() {
        return codeHash;
    }

    public String getClientSubject() {
        return clientSubject;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }
}
