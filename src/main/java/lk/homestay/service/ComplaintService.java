package lk.homestay.service;

import lk.homestay.dao.ComplaintDAO;
import lk.homestay.dao.impl.MySqlComplaintDAO;
import lk.homestay.model.Complaint;
import lk.homestay.model.enums.ComplaintStatus;
import lk.homestay.model.enums.Role;
import lk.homestay.util.Session;
import lk.homestay.util.ValidationException;
import lk.homestay.util.Validator;

import java.time.LocalDateTime;
import java.util.List;

public class ComplaintService {

    public static final int MAX_DESCRIPTION = 2000;

    private final ComplaintDAO complaintDAO;

    public ComplaintService(ComplaintDAO complaintDAO) {
        this.complaintDAO = complaintDAO;
    }

    public ComplaintService() {
        this(new MySqlComplaintDAO());
    }

    public int submitComplaint(String category, String description) throws ValidationException {
        Session.requireRole(Role.GUEST, Role.HOST);

        if (Validator.isBlank(category) || !isValidCategory(category.trim())) {
            throw new ValidationException("Please choose a category.");
        }
        if (Validator.isBlank(description)) {
            throw new ValidationException("Please describe the problem.");
        }
        String trimmedDescription = description.trim();
        if (Validator.exceedsLength(trimmedDescription, MAX_DESCRIPTION)) {
            throw new ValidationException("Description must be " + MAX_DESCRIPTION + " characters or fewer.");
        }

        Complaint complaint = new Complaint();
        complaint.setSubmittedBy(Session.currentUserId());
        complaint.setCategory(category.trim());
        complaint.setDescription(trimmedDescription);
        complaint.setSubmissionDate(LocalDateTime.now());
        complaint.setComplaintStatus(ComplaintStatus.OPEN);

        return complaintDAO.insert(complaint);
    }

    public List<Complaint> getMyComplaints() throws ValidationException {
        Session.requireRole(Role.GUEST, Role.HOST);
        return complaintDAO.findBySubmitter(Session.currentUserId());
    }

    private boolean isValidCategory(String category) {
        for (String c : Complaint.CATEGORIES) {
            if (c.equals(category)) {
                return true;
            }
        }
        return false;
    }
}