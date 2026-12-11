package net.omaima.notificationservice.repositories;

import net.omaima.notificationservice.entities.CreditRequestNotification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CreditRequestNotificationRepository
        extends JpaRepository<CreditRequestNotification, UUID> {

    List<CreditRequestNotification> findAllByClientSubjectOrderByOccurredAtDesc(String clientSubject);
}
