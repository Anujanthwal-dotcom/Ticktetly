package com.ticketly.ticketly.ticket.internal;

import com.ticketly.ticketly.storage.S3Service;
import com.ticketly.ticketly.ticket.Ticket;
import com.ticketly.ticketly.ticket.TicketService;
import com.ticketly.ticketly.ticket.dto.BookTicketRequest;
import com.ticketly.ticketly.ticket.response.TicketResponse;
import com.ticketly.ticketly.user.User;
import com.ticketly.ticketly.user.UserService;
import jakarta.validation.Valid;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;
    private final UserService userService;
    private final S3Service s3Service;

    public TicketController(TicketService ticketService, UserService userService,  S3Service s3Service) {
        this.ticketService = ticketService;
        this.userService = userService;
        this.s3Service = s3Service;
    }

    @GetMapping
    public ResponseEntity<List<TicketResponse>> getUserTickets(@AuthenticationPrincipal OAuth2User principal) {
        User user = getUser(principal);
        List<TicketResponse> tickets = ticketService.getUserTickets(user).stream()
            .map(TicketResponse::from)
            .toList();
        return ResponseEntity.ok(tickets);
    }

    @PostMapping
    public ResponseEntity<?> bookTicket(@AuthenticationPrincipal OAuth2User principal,
                                        @Valid @RequestBody BookTicketRequest body) {
        User user = getUser(principal);

        Ticket ticket = ticketService.bookTicketWithPdf(body.showId(), user, body.paymentIntentId());
        return ResponseEntity.ok(TicketResponse.from(ticket));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getTicket(@AuthenticationPrincipal OAuth2User principal,
                                       @PathVariable Long id) {
        Ticket ticket = ticketService.getTicketById(id);
        User user = getUser(principal);

        if (!ticket.getUser().getId().equals(user.getId())) {
            return ResponseEntity.status(403).body(Map.of("error", "You can only view your own tickets"));
        }

        return ResponseEntity.ok(TicketResponse.from(ticket));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> downloadTicket(@AuthenticationPrincipal OAuth2User principal,
                                                   @PathVariable Long id) {
        Ticket ticket = ticketService.getTicketById(id);
        User user = getUser(principal);

        if (!ticket.getUser().getId().equals(user.getId())) {
            return ResponseEntity.status(403).build();
        }

        if (ticket.getTicketPdfUrl() == null) {
            return ResponseEntity.status(404).build();
        }
        byte[] pdfData = s3Service.downloadPdf(ticket.getTicketPdfUrl());

        ByteArrayResource resource = new ByteArrayResource(pdfData);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(resource.contentLength())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"ticket-" + id + ".pdf\"")
                .body(resource);
    }

    private User getUser(OAuth2User principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized");
        }
        return userService.getUserByEmail(principal.getAttribute("email"));
    }
}
