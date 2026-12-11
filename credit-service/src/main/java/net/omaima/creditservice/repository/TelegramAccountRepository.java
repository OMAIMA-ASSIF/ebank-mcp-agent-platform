package net.omaima.creditservice.repository;

import net.omaima.creditservice.entities.TelegramAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TelegramAccountRepository extends JpaRepository<TelegramAccount, String> {

    boolean existsByTelegramChatId(String telegramChatId);

    Optional<TelegramAccount> findByTelegramChatId(String telegramChatId);
}
