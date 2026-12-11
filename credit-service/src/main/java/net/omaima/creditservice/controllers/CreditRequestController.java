package net.omaima.creditservice.controllers;

import jakarta.validation.Valid;
import net.omaima.creditservice.entities.CreditRequest;
import net.omaima.creditservice.enums.CreditRequestChannel;
import net.omaima.creditservice.services.CreditRequestService;
import net.omaima.creditservice.services.TelegramAccountLinkService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/credit-requests")
public class CreditRequestController {

    private final CreditRequestService service;
    private final TelegramAccountLinkService telegramAccountLinkService;

    public CreditRequestController(
            CreditRequestService service,
            TelegramAccountLinkService telegramAccountLinkService
    ) {
        this.service = service;
        this.telegramAccountLinkService = telegramAccountLinkService;
    }

    @PostMapping("/telegram-link")
    public TelegramLinkCodeResponse createTelegramLinkCode(Principal principal) {
        TelegramAccountLinkService.LinkCode linkCode =
                telegramAccountLinkService.issueCode(authenticatedSubject(principal));
        return new TelegramLinkCodeResponse(linkCode.code(), linkCode.expiresAt());
    }

    @PostMapping("/telegram-link/consume")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void consumeTelegramLinkCode(@Valid @RequestBody ConsumeTelegramLinkRequest request) {
        telegramAccountLinkService.linkChat(request.code(), request.telegramChatId());
    }

    @PostMapping
    public ResponseEntity<CreditRequestResponse> create(
            @Valid @RequestBody CreateCreditRequest request,
            Principal principal
    ) {
        String clientSubject = authenticatedSubject(principal);
        CreditRequest created = service.create(
                request.amount(),
                request.duration(),
                clientSubject,
                CreditRequestChannel.ANGULAR
        );
        URI location = URI.create("/credit-requests/" + created.getReference());
        return ResponseEntity.created(location).body(CreditRequestResponse.from(created));
    }

    @GetMapping("/mine")
    public List<CreditRequestResponse> findMine(Principal principal) {
        String clientSubject = authenticatedSubject(principal);
        return service.findAllForClient(clientSubject).stream()
                .map(CreditRequestResponse::from)
                .toList();
    }

    @GetMapping("/{reference}")
    public CreditRequestResponse findOne(
            @PathVariable String reference,
            Principal principal
    ) {
        String clientSubject = authenticatedSubject(principal);
        return service.findForClient(reference, clientSubject)
                .map(CreditRequestResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private String authenticatedSubject(Principal principal) {
        if (principal == null || principal.getName() == null || principal.getName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return principal.getName();
    }
}
