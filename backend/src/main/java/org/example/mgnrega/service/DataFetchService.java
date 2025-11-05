package org.example.mgnrega.service;

import org.example.mgnrega.model.DistrictMetrics;
import org.example.mgnrega.repository.MetricsRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * DataFetchService
 *
 * - fetchAndStoreDistrictMonth: fetch single district-month (existing usage)
 * - fetchAndStoreStateMonth: fetch all district records for a given state+finYear+month,
 *   store them into MongoDB (used by scheduled job).
 *
 * NOTE: adapt JSON-parsing to match the actual data.gov.in response structure in your project.
 */
@Service
public class DataFetchService {

    private final RestTemplate rest;
    private final MetricsRepository metricsRepo;

    @Value("${mgnrega.dataGov.base:https://api.data.gov.in/resource/ee03643a-ee4c-48c2-ac30-9f2ff26ab722}")
    private String baseUrl;

    @Value("${api-key:}")
    private String configuredApiKey;

    public DataFetchService(MetricsRepository metricsRepo) {
        this.rest = new RestTemplate();
        this.metricsRepo = metricsRepo;
    }

    /**
     * Fetch and store a single district-month entry.
     * monthKey is expected in the same format you use in DB (e.g. "2024-2025-Dec" or "2024-Dec").
     */
    public DistrictMetrics fetchAndStoreDistrictMonth(String districtCode, String monthKey) {
        try {
            String url = buildDistrictUrl(districtCode, monthKey, this.configuredApiKey);
            HttpEntity<Void> req = buildJsonRequest();
            ResponseEntity<Map> resp = rest.exchange(url, HttpMethod.GET, req, Map.class);
            if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null) {
                Object records = resp.getBody().get("records");
                if (records instanceof List && !((List) records).isEmpty()) {
                    Map rec = (Map) ((List) records).get(0);
                    DistrictMetrics dm = mapRecordToDistrictMetrics(districtCode, monthKey, rec);
                    dm.setFetchedAt(Instant.now());
                    metricsRepo.save(dm);
                    return dm;
                }
            }
        } catch (Exception ex) {
            System.err.println("fetchAndStoreDistrictMonth failed: " + ex.getMessage());
        }
        return null;
    }

    /**
     * New method used by DataScheduler:
     * Fetch all district records for a state+finYear+month from external API and persist to MongoDB.
     *
     * @param stateName state name (e.g., "MAHARASHTRA")
     * @param finYear   financial year string (e.g., "2024-2025")
     * @param month     short month string (e.g., "Dec")
     * @param apiKey    optional apiKey override; if blank, configuredApiKey will be used
     * @return
     */
    public int fetchAndStoreStateMonth(String stateName, String finYear, String month, String apiKey) {
        try {
            String usedApiKey = (apiKey != null && !apiKey.isBlank()) ? apiKey : this.configuredApiKey;
            String monthKey = String.format("%s-%s", finYear.trim(), month.trim());
            String url = buildStateUrl(stateName, monthKey, usedApiKey);

            HttpEntity<Void> req = buildJsonRequest();
            ResponseEntity<Map> resp = rest.exchange(url, HttpMethod.GET, req, Map.class);
            if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
                System.err.println("fetchAndStoreStateMonth: external API returned non-2xx or empty body");
                return 0;
            }

            Object records = resp.getBody().get("records");
            if (!(records instanceof List)) {
                System.err.println("fetchAndStoreStateMonth: no records array in response");
                return 0;
            }

            List recs = (List) records;
            for (Object o : recs) {
                if (!(o instanceof Map)) continue;
                Map rec = (Map) o;
                // Attempt to extract district code from the record; fallback to a field or skip.
                String districtCode = String.valueOf(rec.getOrDefault("district_code", rec.getOrDefault("district_code_2011", "UNKNOWN")));
                DistrictMetrics dm = mapRecordToDistrictMetrics(districtCode, monthKey, rec);
                dm.setStateName(stateName);
                dm.setFetchedAt(Instant.now());
                try {
                    metricsRepo.save(dm);
                } catch (Exception e) {
                    // log and continue with other records
                    System.err.println("Failed to save metrics for district " + districtCode + ": " + e.getMessage());
                }
            }

            System.out.println("fetchAndStoreStateMonth: saved " + recs.size() + " records for " + stateName + " / " + monthKey);
        } catch (Exception ex) {
            System.err.println("fetchAndStoreStateMonth failed: " + ex.getMessage());
        }
        return 0;
    }

    /* --------------------------
       Helper builders / parsers
       -------------------------- */

    private HttpEntity<Void> buildJsonRequest() {
        HttpHeaders headers = new HttpHeaders();
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        return new HttpEntity<>(headers);
    }

    // Build a state-level URL; adjust query params to match the real API contract you used previously.
    private String buildStateUrl(String stateName, String monthKey, String apiKey) {
        // Example: using "state_name" & "month" as query params; adapt if your API expects different names.
        StringBuilder sb = new StringBuilder(baseUrl);
        sb.append("?limit=500"); // try to get many records; adjust paging if needed
        sb.append("&filters[state_name]=").append(encode(stateName));
        sb.append("&filters[month]=").append(encode(monthKey));
        if (apiKey != null && !apiKey.isBlank()) sb.append("&api-key=").append(encode(apiKey));
        return sb.toString();
    }

    private String buildDistrictUrl(String districtCode, String monthKey, String apiKey) {
        StringBuilder sb = new StringBuilder(baseUrl);
        sb.append("?limit=1");
        sb.append("&filters[district_code]=").append(encode(districtCode));
        sb.append("&filters[month]=").append(encode(monthKey));
        if (apiKey != null && !apiKey.isBlank()) sb.append("&api-key=").append(encode(apiKey));
        return sb.toString();
    }

    private String encode(String s) {
        try {
            return java.net.URLEncoder.encode(s, java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception e) {
            return s;
        }
    }

    // Map a single external record map -> DistrictMetrics. Adjust field names to match your API response.
    private DistrictMetrics mapRecordToDistrictMetrics(String districtCode, String monthKey, Map rec) {
        DistrictMetrics dm = new DistrictMetrics();
        dm.setDistrictCode(districtCode);
        dm.setMonth(monthKey);
        dm.setDistrictName(String.valueOf(rec.getOrDefault("district_name", rec.getOrDefault("district", "Unknown"))));
        dm.setStateName(String.valueOf(rec.getOrDefault("state_name", "MAHARASHTRA")));

        dm.setPeopleWorked(parseLongSafe(rec.get("people_worked")));
        // some APIs use "persondays" or "total_persondays" - try both
        long pd = parseLongSafe(rec.get("persondays"));
        if (pd == 0) pd = parseLongSafe(rec.get("person_days"));
        dm.setPersondays(pd);

        double avgW = parseDoubleSafe(rec.getOrDefault("average_wage", rec.get("avg_wage")));
        dm.setAvgWage(avgW);

        double pending = parseDoubleSafe(rec.getOrDefault("payments_pending_percent", rec.get("payments_pending")));
        dm.setPaymentsPendingPercent(pending);

        return dm;
    }

    private long parseLongSafe(Object o) {
        try {
            if (o == null) return 0L;
            String s = String.valueOf(o).replaceAll("[^0-9-]", "");
            if (s.isBlank()) return 0L;
            return Long.parseLong(s);
        } catch (Exception e) {
            return 0L;
        }
    }

    private double parseDoubleSafe(Object o) {
        try {
            if (o == null) return 0.0;
            String s = String.valueOf(o).replaceAll("[^0-9.\\-]", "");
            if (s.isBlank()) return 0.0;
            return Double.parseDouble(s);
        } catch (Exception e) {
            return 0.0;
        }
    }
}
