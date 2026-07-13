package com.example.searchservice.controller;

import com.example.searchservice.model.Document;
import com.example.searchservice.service.SearchService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;
import java.util.Map;

@Controller
public class SearchController {

    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping("/")
    public String searchPage() {
        return "search";
    }

    @GetMapping("/search")
    @ResponseBody
    public ResponseEntity<?> search(
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestParam("q") String query) {

        if (tenantId == null || tenantId.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "X-Tenant-Id header is required."));
        }

        if (query == null || query.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Query parameter 'q' is required."));
        }

        try {
            List<Document> results = searchService.search(tenantId, query);
            return ResponseEntity.ok(results);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", "Search failed: " + e.getMessage()));
        }
    }
}
