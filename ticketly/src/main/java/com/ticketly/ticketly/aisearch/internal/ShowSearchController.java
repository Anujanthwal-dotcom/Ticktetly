package com.ticketly.ticketly.aisearch.internal;

import com.ticketly.ticketly.aisearch.ShowSearchService;
import com.ticketly.ticketly.show.ShowResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ai-search")
public class ShowSearchController {

    private final ShowSearchService showSearchService;

    public ShowSearchController(ShowSearchService showSearchService) {
        this.showSearchService = showSearchService;
    }

    @GetMapping("/search")
    public ResponseEntity<?> aiSearch(@RequestParam String q) {
        if (q == null || q.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Query parameter 'q' is required"));
        }
        List<ShowResponse> results = showSearchService.search(q).stream()
            .map(ShowResponse::from)
            .toList();
        return ResponseEntity.ok(results);
    }
}
