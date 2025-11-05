package org.example.mgnrega.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "district_metrics_history")
public class DistrictMetricsHistory {
    @Id
    private String historyId;
    private String canonicalId;
    private DistrictMetrics snapshot;
    private Instant storedAt;
    public DistrictMetricsHistory(){}
    // getters/setters...
    public String getHistoryId(){return historyId;}
    public void setHistoryId(String h){this.historyId=h;}
    public String getCanonicalId(){return canonicalId;}
    public void setCanonicalId(String c){this.canonicalId=c;}
    public DistrictMetrics getSnapshot(){return snapshot;}
    public void setSnapshot(DistrictMetrics s){this.snapshot=s;}
    public Instant getStoredAt(){return storedAt;}
    public void setStoredAt(Instant i){this.storedAt=i;}
}
