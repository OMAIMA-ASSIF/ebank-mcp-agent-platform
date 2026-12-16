package net.omaima.notificationservice.controllers;

import net.omaima.notificationservice.services.NotificationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public List<NotificationResponse> findMine(Principal principal) {
        return notificationService.findAllForClient(principal.getName()).stream()
                .map(NotificationResponse::from)
                .toList();
    }
}
