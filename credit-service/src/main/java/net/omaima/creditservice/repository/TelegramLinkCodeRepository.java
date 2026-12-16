package net.omaima.creditservice.repository;

import net.omaima.creditservice.entities.TelegramLinkCode;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TelegramLinkCodeRepository extends JpaRepository<TelegramLinkCode, String> {

    void deleteAllByClientSubject(String clientSubject);
}
