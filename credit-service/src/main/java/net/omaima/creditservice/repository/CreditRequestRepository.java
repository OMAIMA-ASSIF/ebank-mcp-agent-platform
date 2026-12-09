package net.omaima.creditservice.repository;

import net.omaima.creditservice.entities.CreditRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CreditRequestRepository extends JpaRepository<CreditRequest, Long> {

    List<CreditRequest> findAllByClientSubjectOrderBySubmittedAtDesc(String clientSubject);

    Optional<CreditRequest> findByReferenceAndClientSubject(String reference, String clientSubject);
}
