package com.ehps.dto;

/**
 * DTO for incoming ticket creation requests from the frontend.
 */
public class TicketRequest {

    private String customer;
    private int customerValue;
    private String issueType;
    private String description;
    private String severity; // CRITICAL, HIGH, MEDIUM, LOW

    // EPS process attributes (optional - defaulted server-side if omitted).
    private int arrivalTime; // AT - discrete time units
    private int burstTime;   // BT - discrete time units

    public TicketRequest() {}

    public int getArrivalTime() { return arrivalTime; }
    public void setArrivalTime(int arrivalTime) { this.arrivalTime = arrivalTime; }

    public int getBurstTime() { return burstTime; }
    public void setBurstTime(int burstTime) { this.burstTime = burstTime; }

    public String getCustomer() { return customer; }
    public void setCustomer(String customer) { this.customer = customer; }

    public int getCustomerValue() { return customerValue; }
    public void setCustomerValue(int customerValue) { this.customerValue = customerValue; }

    public String getIssueType() { return issueType; }
    public void setIssueType(String issueType) { this.issueType = issueType; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }
}
