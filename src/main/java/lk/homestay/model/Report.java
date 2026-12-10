package lk.homestay.model;

import lk.homestay.model.enums.*;
import java.time.*;

public class Report {
    private int reportId;
    private int reportedBy;
    private ReportItemType reportedItemType;
    private int reportedItemId;
    private String reason;
    private LocalDateTime submissionDate;
    private ReportStatus reportStatus;
    private String reportedByName;

    public int getReportId() { return reportId; }
    public void setReportId(int reportId) { this.reportId = reportId; }
    public int getReportedBy() { return reportedBy; }
    public void setReportedBy(int reportedBy) { this.reportedBy = reportedBy; }
    public ReportItemType getReportedItemType() { return reportedItemType; }
    public void setReportedItemType(ReportItemType reportedItemType) { this.reportedItemType = reportedItemType; }
    public int getReportedItemId() { return reportedItemId; }
    public void setReportedItemId(int reportedItemId) { this.reportedItemId = reportedItemId; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public LocalDateTime getSubmissionDate() { return submissionDate; }
    public void setSubmissionDate(LocalDateTime submissionDate) { this.submissionDate = submissionDate; }
    public ReportStatus getReportStatus() { return reportStatus; }
    public void setReportStatus(ReportStatus reportStatus) { this.reportStatus = reportStatus; }
    public String getReportedByName() { return reportedByName; }
    public void setReportedByName(String reportedByName) { this.reportedByName = reportedByName; }
}
