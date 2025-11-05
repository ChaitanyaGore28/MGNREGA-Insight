package org.example.mgnrega.scheduler;

import org.example.mgnrega.service.DataFetchService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class DataScheduler {
    private final DataFetchService fetchService;
    private final String apiKey;

    public DataScheduler(DataFetchService fetchService,
                         @Value("${mgnrega.data-gov.api-key:}") String apiKey) {
        this.fetchService = fetchService;
        this.apiKey = apiKey;
    }

    @Scheduled(cron = "0 30 3 * * *")
    public void dailyUpdate() {
        String finYear = getCurrentFinancialYear();
        String month = getCurrentMonthShort();
        fetchService.fetchAndStoreStateMonth("MAHARASHTRA", finYear, month, apiKey);
    }

    private String getCurrentFinancialYear() {
        java.time.LocalDate now = java.time.LocalDate.now();
        int year = now.getYear();
        int month = now.getMonthValue();
        if (month >= 4) {
            return String.format("%d-%d", year, year+1);
        } else {
            return String.format("%d-%d", year-1, year);
        }
    }

    private String getCurrentMonthShort() {
        java.time.Month m = java.time.LocalDate.now().getMonth();
        String s = m.name().substring(0, 1) + m.name().substring(1,3).toLowerCase();
        return s;
    }
}
