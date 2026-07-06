package com.ticketly.ticketly.show.internal;

import com.ticketly.ticketly.show.Show;
import com.ticketly.ticketly.show.ShowService;
import com.ticketly.ticketly.show.dto.CreateShowRequest;
import com.ticketly.ticketly.show.ShowResponse;
import com.ticketly.ticketly.user.User;
import com.ticketly.ticketly.user.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/shows")
public class ShowController {

    private final ShowService showService;
    private final UserService userService;

    public ShowController(ShowService showService, UserService userService) {
        this.showService = showService;
        this.userService = userService;
    }

    @GetMapping
    public ResponseEntity<List<ShowResponse>> getUpcomingShows() {
        return ResponseEntity.ok(showService.getUpcomingShows());
    }

    @GetMapping("/past")
    public ResponseEntity<List<ShowResponse>> getPastShows() {
        return ResponseEntity.ok(showService.getPastShows());
    }

    @GetMapping("/search")
    public ResponseEntity<List<ShowResponse>> searchShows(@RequestParam String q) {
        List<ShowResponse> shows = showService.searchShows(q).stream()
            .map(ShowResponse::from)
            .toList();
        return ResponseEntity.ok(shows);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ShowResponse> getShowById(@PathVariable Long id) {
        return ResponseEntity.ok(showService.getShowById(id));
    }

    @PostMapping
    public ResponseEntity<?> createShow(@AuthenticationPrincipal OAuth2User principal,
                                        @Valid @RequestBody CreateShowRequest body) {
        if (principal == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }

        User user = userService.getUserByEmail(principal.getAttribute("email"));

        Show show = showService.createShow(
            body.title(), body.description(), body.showDateTime(),
            body.venue(), body.totalSeats(), body.price(), user
        );

        return ResponseEntity.ok(ShowResponse.from(show));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteShow(@AuthenticationPrincipal OAuth2User principal,
                                        @PathVariable Long id) {
        if (principal == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }

        User user = userService.getUserByEmail(principal.getAttribute("email"));
        showService.deleteShow(id, user);
        return ResponseEntity.noContent().build();
    }
}
