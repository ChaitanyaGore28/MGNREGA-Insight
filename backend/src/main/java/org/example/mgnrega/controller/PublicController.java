package org.example.mgnrega.controller;

import org.example.mgnrega.model.DistrictMetrics;
import org.example.mgnrega.repository.MetricsRepository;
import org.example.mgnrega.service.CacheService;
import org.example.mgnrega.service.DataFetchService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class PublicController {

    private final MetricsRepository metricsRepo;
    private final CacheService cacheService;
    private final DataFetchService dataFetchService;
    private final List<Map<String,String>> maharashtraDistricts;

    public PublicController(MetricsRepository metricsRepo,
                            CacheService cacheService,
                            DataFetchService dataFetchService,
                            List<Map<String,String>> maharashtraDistricts) {
        this.metricsRepo = metricsRepo;
        this.cacheService = cacheService;
        this.dataFetchService = dataFetchService;
        this.maharashtraDistricts = maharashtraDistricts;
    }

    // Always return built-in list so frontend always shows all districts
    @GetMapping("/districts")
    public ResponseEntity<List<Map<String,String>>> listDistricts() {
        return ResponseEntity.ok(maharashtraDistricts);
    }

    /**
     * GET /api/district/{code}
     * Optional params:
     *  - finYear (e.g., 2024-2025)
     *  - month (e.g., Dec)
     *
     * If month+finYear provided -> try DB. If not present -> fetch from data.gov.in, save to DB & cache, then return.
     * Otherwise return latest + trend from DB.
     */
    @GetMapping("/district/{code}")
    public ResponseEntity<?> getDistrictMetrics(
            @PathVariable String code,
            @RequestParam(value = "finYear", required = false) String finYear,
            @RequestParam(value = "month", required = false) String month,
            @RequestParam(value = "limit", defaultValue = "6") int limit
    ) {
        // If month+finYear provided, look up that exact month key
        if (finYear != null && month != null && !finYear.isBlank() && !month.isBlank()) {
            String monthKey = String.format("%s-%s", finYear.trim(), month.trim());
            // 1) try cache
            Object cached = cacheService.getDistrictMonthCache(code, finYear.trim(), month.trim());
            if (cached instanceof Map) {
                return ResponseEntity.ok(cached);
            }

            // 2) try DB
            DistrictMetrics dm = metricsRepo.findFirstByDistrictCodeAndMonth(code, monthKey);
            if (dm != null) {
                Map<String,Object> payload = buildResponseForSingle(dm, Collections.emptyList());
                cacheService.cacheDistrictMonth(code, finYear, month, payload);
                return ResponseEntity.ok(payload);
            }

            // 3) fetch from external API, save, cache, return (DataFetchService handles errors)
            DistrictMetrics fetched = dataFetchService.fetchAndStoreDistrictMonth(code, monthKey);
            if (fetched != null) {
                Map<String,Object> payload = buildResponseForSingle(fetched, Collections.emptyList());
                cacheService.cacheDistrictMonth(code, finYear, month, payload);
                return ResponseEntity.ok(payload);
            } else {
                return ResponseEntity.status(404).body(Map.of("status","not_found","message","No data for given district+month and external fetch failed","district",code,"month",monthKey));
            }
        }

        // No specific month requested: return latest + trend
        List<DistrictMetrics> history = metricsRepo.findByDistrictCodeOrderByFetchedAtDesc(code);
        if (history == null || history.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("status","not_found","message","No data for district in DB","district",code));
        }

        DistrictMetrics latest = history.get(0);
        // build small trend from most-recent 'limit' records (reverse to chronological)
        List<DistrictMetrics> trendList = history.stream().limit(limit).collect(Collectors.toList());
        Collections.reverse(trendList);

        Map<String,Object> payload = buildResponseForSingle(latest, trendList);
        return ResponseEntity.ok(payload);
    }

    // Build simple response
    private Map<String,Object> buildResponseForSingle(DistrictMetrics dm, List<DistrictMetrics> trendList) {
        Map<String,Object> metrics = new LinkedHashMap<>();
        metrics.put("peopleWorked", dm.getPeopleWorked());
        metrics.put("persondays", dm.getPersondays());
        metrics.put("avgWage", dm.getAvgWage());
        metrics.put("paymentsPendingPercent", dm.getPaymentsPendingPercent());
        metrics.put("districtName", dm.getDistrictName());
        metrics.put("districtCode", dm.getDistrictCode());
        metrics.put("month", dm.getMonth());
        metrics.put("fetchedAt", dm.getFetchedAt());

        // Build trend points (month label -> peopleWorked)
        List<Map<String,Object>> trend = new ArrayList<>();
        for (DistrictMetrics t : trendList) {
            Map<String,Object> p = new LinkedHashMap<>();
            p.put("month", t.getMonth());
            p.put("value", t.getPeopleWorked());
            trend.add(p);
        }

        String summary = String.format("In %s, %s provided work to %s families — Avg wage ₹%s/day. %s%% payments pending.",
                Optional.ofNullable(dm.getMonth()).orElse("this month"),
                Optional.ofNullable(dm.getDistrictName()).orElse("the district"),
                String.format("%,d", dm.getPeopleWorked()),
                Math.round(dm.getAvgWage()),
                Math.round(dm.getPaymentsPendingPercent())
        );

        Map<String,Object> out = new LinkedHashMap<>();
        out.put("status","ok");
        out.put("metrics", metrics);
        out.put("trend", trend);
        out.put("summary", summary);
        out.put("lastUpdated", dm.getFetchedAt() != null ? dm.getFetchedAt().toString() : Instant.now().toString());
        return out;
    }

    /**
     * Example state aggregate endpoint (unchanged)
     * GET /api/state/aggregate/{month}?finYear=...&state=...
     */
    @GetMapping("/state/aggregate/{month}")
    public Map<String,Object> getStateAggregate(@PathVariable String month, @RequestParam String finYear, @RequestParam String state) {
        String monthKey = finYear + "-" + month.trim();
        String stateName = state.trim().toUpperCase();
        Object cached = cacheService.getStateMonthCache(stateName, finYear, month);
        if (cached instanceof Map) return (Map<String,Object>) cached;

        List<DistrictMetrics> list = metricsRepo.findByMonthAndStateName(monthKey, stateName);
        if (list == null || list.isEmpty()) {
            return Map.of("status","ok","month",monthKey,"state",stateName,"avg_people_worked",0.0,"avg_wage",0.0,"records",0,"message","No records found for this state and month");
        }
        double avgPeopleWorked = list.stream().mapToLong(DistrictMetrics::getPeopleWorked).average().orElse(0.0);
        double avgWage = list.stream().mapToDouble(DistrictMetrics::getAvgWage).average().orElse(0.0);
        Map<String,Object> response = new LinkedHashMap<>();
        response.put("status","ok");
        response.put("month",monthKey);
        response.put("state",stateName);
        response.put("records", list.size());
        response.put("avg_people_worked", avgPeopleWorked);
        response.put("avg_wage", avgWage);
        response.put("message","Computed from MongoDB");
        cacheService.cacheStateMonth(stateName, finYear, month, response);
        return response;
    }
}
