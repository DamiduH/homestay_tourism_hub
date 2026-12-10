package lk.homestay.model;

import java.time.*;

public class UnavailablePeriod {
    private int unavailableId;
    private int propertyId;
    private LocalDate startDate;
    private LocalDate endDate;
    private String reason;

    public int getUnavailableId() { return unavailableId; }
    public void setUnavailableId(int unavailableId) { this.unavailableId = unavailableId; }
    public int getPropertyId() { return propertyId; }
    public void setPropertyId(int propertyId) { this.propertyId = propertyId; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
