package org.example.mgnrega.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "metrics")
public class DistrictMetrics {

    @Id
    private String id;

    private String districtCode;
    private String districtName;
    private String stateName;
    private String month; // e.g., "2024-2025-Dec" or "2024-Dec" depending on your convention
    private long peopleWorked;
    private long persondays;
    private double avgWage;
    private double paymentsPendingPercent;
    private Instant fetchedAt;

    // getters & setters

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getDistrictCode() { return districtCode; }
    public void setDistrictCode(String districtCode) { this.districtCode = districtCode; }

    public String getDistrictName() { return districtName; }
    public void setDistrictName(String districtName) { this.districtName = districtName; }

    public String getStateName() { return stateName; }
    public void setStateName(String stateName) { this.stateName = stateName; }

    public String getMonth() { return month; }
    public void setMonth(String month) { this.month = month; }

    public long getPeopleWorked() { return peopleWorked; }
    public void setPeopleWorked(long peopleWorked) { this.peopleWorked = peopleWorked; }

    public long getPersondays() { return persondays; }
    public void setPersondays(long persondays) { this.persondays = persondays; }

    public double getAvgWage() { return avgWage; }
    public void setAvgWage(double avgWage) { this.avgWage = avgWage; }

    public double getPaymentsPendingPercent() { return paymentsPendingPercent; }
    public void setPaymentsPendingPercent(double paymentsPendingPercent) { this.paymentsPendingPercent = paymentsPendingPercent; }

    public Instant getFetchedAt() { return fetchedAt; }
    public void setFetchedAt(Instant fetchedAt) { this.fetchedAt = fetchedAt; }
}
