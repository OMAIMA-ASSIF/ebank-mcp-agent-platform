package net.omaima.creditservice.repository;

import net.omaima.creditservice.entities.CreditRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface CreditRequestRepository extends JpaRepository<CreditRequest, Long> {

    List<CreditRequest> findAllByClientSubjectOrderBySubmittedAtDesc(String clientSubject);

    Optional<CreditRequest> findByReferenceAndClientSubject(String reference, String clientSubject);

    List<CreditRequest> findAllByOrderBySubmittedAtDesc();

    List<CreditRequest> findAllBySubmittedAtGreaterThanEqualAndSubmittedAtLessThan(
            Instant startInclusive,
            Instant endExclusive
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select request from CreditRequest request where request.reference = :reference")
    Optional<CreditRequest> findByReferenceForUpdate(@Param("reference") String reference);
}
