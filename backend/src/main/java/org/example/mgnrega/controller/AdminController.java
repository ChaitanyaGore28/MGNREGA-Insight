package org.example.mgnrega.controller;

import org.example.mgnrega.service.DataFetchService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin")
public class AdminController {
    private final DataFetchService fetchService;
    public AdminController(DataFetchService fetchService) { this.fetchService = fetchService; }

    @PostMapping("/refresh")
    public ResponseEntity<?> refreshNow(@RequestParam String state,
                                        @RequestParam String finYear,
                                        @RequestParam String month,
                                        @RequestHeader(value = "x-api-key", required = false) String apiKey) {
        int processed = fetchService.fetchAndStoreStateMonth(state, finYear, month, apiKey);
        return ResponseEntity.ok().body(java.util.Map.of("status", "ok", "processed", processed, "state", state, "month", month));
    }
}
