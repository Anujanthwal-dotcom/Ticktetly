package com.ticketly.ticketly.aisearch;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticketly.ticketly.aisearch.internal.ShowSearchCriteria;
import com.ticketly.ticketly.aisearch.internal.ShowSpecifications;
import com.ticketly.ticketly.show.Show;
import com.ticketly.ticketly.show.ShowService;
import dev.langchain4j.model.chat.ChatModel;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ShowSearchService {

    private static final String SYSTEM_PROMPT = """
        You are a show search assistant. Extract search filters from the user's natural language query about shows/events.
        Return a JSON object with these fields (use null for unspecified filters):
        - "keyword": text to search in show title or description
        - "venue": venue name, if mentioned
        - "minPrice": minimum price in dollars (number), if mentioned
        - "maxPrice": maximum price in dollars (number), if mentioned
        - "dateFrom": ISO date-time like "2026-07-04T00:00:00" — resolve relative dates like "this weekend", "tomorrow", "next week"
        - "dateTo": ISO date-time like "2026-07-05T00:00:00"
        Return ONLY the JSON object, no markdown, no other text.
        """;

    private final ChatModel chatModel;
    private final ShowService showService;
    private final ObjectMapper objectMapper;

    public ShowSearchService(ChatModel chatModel, ShowService showService) {
        this.chatModel = chatModel;
        this.showService = showService;
        this.objectMapper = new ObjectMapper();
    }

    public List<Show> search(String query) {
        try {
            String prompt = SYSTEM_PROMPT + "\n\nUser query: " + query;
            String response = chatModel.chat(prompt);

            String json = extractJson(response);
            ShowSearchCriteria criteria = objectMapper.readValue(json, ShowSearchCriteria.class);
            return showService.findAll(ShowSpecifications.withCriteria(criteria));
        } catch (Exception e) {
            return fallbackSearch(query);
        }
    }

    private String extractJson(String raw) {
        String trimmed = raw.trim();
        if (trimmed.startsWith("```")) {
            int start = trimmed.indexOf('\n') + 1;
            int end = trimmed.lastIndexOf("```");
            if (end > start) {
                trimmed = trimmed.substring(start, end).trim();
            }
        }
        if (trimmed.startsWith("{")) {
            return trimmed;
        }
        int braceStart = trimmed.indexOf('{');
        int braceEnd = trimmed.lastIndexOf('}');
        if (braceStart != -1 && braceEnd > braceStart) {
            return trimmed.substring(braceStart, braceEnd + 1);
        }
        return trimmed;
    }

    private List<Show> fallbackSearch(String query) {
        return showService.searchShows(query);
    }
}
