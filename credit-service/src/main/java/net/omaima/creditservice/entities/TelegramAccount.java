package net.omaima.creditservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "telegram_accounts")
public class TelegramAccount {

    @Id
    @Column(name = "client_subject", nullable = false, updatable = false, length = 255)
    private String clientSubject;

    @Column(name = "telegram_chat_id", nullable = false, unique = true, updatable = false, length = 32)
    private String telegramChatId;

    @Column(name = "linked_at", nullable = false, updatable = false)
    private Instant linkedAt;

    protected TelegramAccount() {
    }

    public TelegramAccount(String clientSubject, String telegramChatId, Instant linkedAt) {
        this.clientSubject = clientSubject;
        this.telegramChatId = telegramChatId;
        this.linkedAt = linkedAt;
    }

    public String getClientSubject() {
        return clientSubject;
    }

    public String getTelegramChatId() {
        return telegramChatId;
    }

    public Instant getLinkedAt() {
        return linkedAt;
    }
}
