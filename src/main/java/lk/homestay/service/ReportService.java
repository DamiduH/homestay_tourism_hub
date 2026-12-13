package lk.homestay.service;

import lk.homestay.dao.PropertyDAO;
import lk.homestay.dao.ReportDAO;
import lk.homestay.dao.ReviewDAO;
import lk.homestay.dao.UserDAO;
import lk.homestay.dao.impl.MySqlReportDAO;
import lk.homestay.dao.impl.MySqlReviewDAO;
import lk.homestay.model.Report;
import lk.homestay.model.enums.ReportItemType;
import lk.homestay.model.enums.ReportStatus;
import lk.homestay.model.enums.Role;
import lk.homestay.util.Session;
import lk.homestay.util.ValidationException;
import lk.homestay.util.Validator;

import java.time.LocalDateTime;

public class ReportService {

    public static final int MAX_REASON = 255;

    private final ReportDAO reportDAO;
    private final PropertyDAO propertyDAO;
    private final UserDAO userDAO;
    private final ReviewDAO reviewDAO;

    public ReportService(ReportDAO reportDAO, PropertyDAO propertyDAO, UserDAO userDAO, ReviewDAO reviewDAO) {
        this.reportDAO = reportDAO;
        this.propertyDAO = propertyDAO;
        this.userDAO = userDAO;
        this.reviewDAO = reviewDAO;
    }

    public ReportService(PropertyDAO propertyDAO, UserDAO userDAO) {
        this(new MySqlReportDAO(), propertyDAO, userDAO, new MySqlReviewDAO());
    }

    public int submitReport(ReportItemType type, int itemId, String reason) throws ValidationException {
        Session.requireRole(Role.GUEST, Role.HOST);

        if (type == null) {
            throw new ValidationException("Please choose what you are reporting.");
        }

        validateTargetItem(type, itemId);

        if (Validator.isBlank(reason)) {
            throw new ValidationException("Please give a reason for the report.");
        }
        String trimmedReason = reason.trim();
        if (Validator.exceedsLength(trimmedReason, MAX_REASON)) {
            throw new ValidationException("Reason must be " + MAX_REASON + " characters or fewer.");
        }

        Report report = new Report();
        report.setReportedBy(Session.currentUserId());
        report.setReportedItemType(type);
        report.setReportedItemId(itemId);
        report.setReason(trimmedReason);
        report.setSubmissionDate(LocalDateTime.now());
        report.setReportStatus(ReportStatus.PENDING);

        return reportDAO.insert(report);
    }

    private void validateTargetItem(ReportItemType type, int itemId) throws ValidationException {
        if (itemId <= 0) {
            throw new ValidationException("The reported item does not exist.");
        }

        switch (type) {
            case PROPERTY:
                if (propertyDAO == null || propertyDAO.findById(itemId) == null) {
                    throw new ValidationException("The reported item does not exist.");
                }
                break;
            case USER:
                if (userDAO == null || userDAO.findById(itemId) == null) {
                    throw new ValidationException("The reported item does not exist.");
                }
                if (itemId == Session.currentUserId()) {
                    throw new ValidationException("You cannot report yourself.");
                }
                break;
            case REVIEW:
                if (reviewDAO == null || reviewDAO.findById(itemId) == null) {
                    throw new ValidationException("The reported item does not exist.");
                }
                break;
            default:
                throw new ValidationException("The reported item does not exist.");
        }
    }
}