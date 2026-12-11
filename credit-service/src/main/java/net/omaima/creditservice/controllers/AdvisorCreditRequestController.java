package net.omaima.creditservice.controllers;

import jakarta.validation.Valid;
import net.omaima.creditservice.entities.CreditRequest;
import net.omaima.creditservice.services.CreditRequestService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/advisor/credit-requests")
public class AdvisorCreditRequestController {

    private final CreditRequestService service;

    public AdvisorCreditRequestController(CreditRequestService service) {
        this.service = service;
    }

    @GetMapping
    public List<CreditRequestResponse> findAll() {
        return service.findAllForAdvisor().stream()
                .map(CreditRequestResponse::from)
                .toList();
    }

    @PostMapping("/{reference}/decision")
    public CreditRequestResponse decide(
            @PathVariable String reference,
            @Valid @RequestBody CreditRequestDecisionRequest request
    ) {
        CreditRequest decided = service.decide(reference, request.decision(), request.reason());
        return CreditRequestResponse.from(decided);
    }

    @GetMapping("/statistics")
    public CreditRequestStatisticsResponse getStatistics(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return CreditRequestStatisticsResponse.from(service.getStatistics(from, to));
    }
}
