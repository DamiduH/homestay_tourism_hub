package lk.homestay.ui.guest;

import lk.homestay.dao.impl.MySqlBookingDAO;
import lk.homestay.dao.impl.MySqlPropertyDAO;
import lk.homestay.dao.impl.MySqlUserDAO;
import lk.homestay.model.Booking;
import lk.homestay.model.Facility;
import lk.homestay.model.Property;
import lk.homestay.model.PropertyPhoto;
import lk.homestay.model.UnavailablePeriod;
import lk.homestay.model.enums.ReportItemType;
import lk.homestay.service.BookingService;
import lk.homestay.service.PropertyService;
import lk.homestay.service.ReportService;
import lk.homestay.service.ReviewService;
import lk.homestay.ui.UiUtil;
import lk.homestay.ui.feedback.ReportDialog;
import lk.homestay.ui.feedback.ReviewListPanel;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.MediaTracker;
import java.awt.Window;
import java.io.File;
import java.math.BigDecimal;
import java.net.URL;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class PropertyDetailsDialog extends JDialog {
    private static final int DIALOG_WIDTH = 800;
    private static final int DIALOG_HEIGHT = 650;
    private static final int PHOTO_WIDTH = 200;
    private static final int PHOTO_HEIGHT = 150;

    private final PropertyService propertyService;
    private final BookingService bookingService;
    private final ReviewService reviewService;
    private final ReportService reportService;
    private final int propertyId;

    private Property property;
    private boolean loadSucceeded;
    private DefaultListModel<String> unavailableListModel;
    private JButton bookNowButton;
    private JButton reportListingButton;
    private JButton closeButton;

    public PropertyDetailsDialog(Window owner, int propertyId) {
        super(owner, "Property Details", ModalityType.APPLICATION_MODAL);
        this.propertyService = new PropertyService();
        this.bookingService = new BookingService();
        this.reviewService = new ReviewService(new MySqlBookingDAO(), new MySqlPropertyDAO());
        this.reportService = new ReportService(new MySqlPropertyDAO(), new MySqlUserDAO());
        this.propertyId = propertyId;

        setSize(DIALOG_WIDTH, DIALOG_HEIGHT);
        setLocationRelativeTo(owner);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        try {
            this.property = propertyService.getPropertyDetails(propertyId);
            List<UnavailablePeriod> blockedPeriods = propertyService.getBlockedPeriods(propertyId);
            List<Booking> confirmedBookings = bookingService.getConfirmedBookings(propertyId);

            buildUi(blockedPeriods, confirmedBookings);
            this.loadSucceeded = true;
        } catch (Exception ex) {
            this.loadSucceeded = false;
            UiUtil.handle(owner, ex);
            dispose();
        }
    }

    @Override
    public void setVisible(boolean visible) {
        if (visible && !loadSucceeded) {
            return;
        }
        super.setVisible(visible);
    }

    private void buildUi(List<UnavailablePeriod> blockedPeriods, List<Booking> confirmedBookings) {
        setTitle(safeText(property.getPropertyName()));
        setLayout(new BorderLayout(8, 8));

        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JPanel headerPanel = new JPanel();
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));
        headerPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel nameLabel = new JLabel(safeText(property.getPropertyName()));
        nameLabel.setFont(nameLabel.getFont().deriveFont(Font.BOLD, 20f));
        headerPanel.add(nameLabel);

        JLabel locationLabel = new JLabel(safeText(property.getLocation()));
        locationLabel.setFont(locationLabel.getFont().deriveFont(Font.PLAIN, 14f));
        headerPanel.add(locationLabel);

        contentPanel.add(headerPanel);
        contentPanel.add(Box.createVerticalStrut(12));

        JPanel infoPanel = buildInfoBlock();
        infoPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        contentPanel.add(infoPanel);
        contentPanel.add(Box.createVerticalStrut(12));

        JPanel facilitiesPanel = buildFacilitiesSection();
        facilitiesPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        contentPanel.add(facilitiesPanel);
        contentPanel.add(Box.createVerticalStrut(12));

        JPanel photosPanel = buildPhotosSection();
        photosPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        contentPanel.add(photosPanel);
        contentPanel.add(Box.createVerticalStrut(12));

        JPanel availabilityPanel = buildAvailabilitySection(blockedPeriods, confirmedBookings);
        availabilityPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        contentPanel.add(availabilityPanel);
        contentPanel.add(Box.createVerticalStrut(12));

        JPanel reviewsSectionPanel = new JPanel(new BorderLayout(0, 6));
        reviewsSectionPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel reviewsHeadingLabel = new JLabel("Reviews");
        reviewsHeadingLabel.setFont(reviewsHeadingLabel.getFont().deriveFont(Font.BOLD, 14f));
        reviewsSectionPanel.add(reviewsHeadingLabel, BorderLayout.NORTH);

        ReviewListPanel reviewListPanel = new ReviewListPanel(reviewService, propertyId);
        reviewListPanel.setPreferredSize(new Dimension(720, 220));
        reviewsSectionPanel.add(reviewListPanel, BorderLayout.CENTER);
        contentPanel.add(reviewsSectionPanel);

        JScrollPane mainScrollPane = new JScrollPane(contentPanel);
        mainScrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(mainScrollPane, BorderLayout.CENTER);

        JPanel buttonBarPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        bookNowButton = new JButton("Book now");
        bookNowButton.addActionListener(e -> openBookingDialog());

        reportListingButton = new JButton("Report listing");
        reportListingButton.addActionListener(e -> openReportDialog());

        closeButton = new JButton("Close");
        closeButton.addActionListener(e -> dispose());

        buttonBarPanel.add(bookNowButton);
        buttonBarPanel.add(reportListingButton);
        buttonBarPanel.add(closeButton);
        add(buttonBarPanel, BorderLayout.SOUTH);
    }

    private JPanel buildInfoBlock() {
        JPanel infoPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 12);
        gbc.anchor = GridBagConstraints.NORTHWEST;

        addInfoRow(infoPanel, gbc, 0, "Price per night:", formatMoney(property.getPricePerNight()));
        addInfoRow(infoPanel, gbc, 1, "Max guests:", String.valueOf(property.getMaximumGuests()));
        addInfoRow(infoPanel, gbc, 2, "Host:", safeText(property.getHostName()));
        addInfoRow(infoPanel, gbc, 3, "Contact:", safeText(property.getContactInformation()));

        gbc.gridx = 0;
        gbc.gridy = 4;
        gbc.weightx = 0.0;
        gbc.fill = GridBagConstraints.NONE;
        JLabel descriptionTitleLabel = new JLabel("Description:");
        descriptionTitleLabel.setFont(descriptionTitleLabel.getFont().deriveFont(Font.BOLD));
        infoPanel.add(descriptionTitleLabel, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        JTextArea descriptionArea = new JTextArea(safeText(property.getDescription()));
        descriptionArea.setEditable(false);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        descriptionArea.setOpaque(false);
        descriptionArea.setBorder(BorderFactory.createEmptyBorder());
        infoPanel.add(descriptionArea, gbc);

        return infoPanel;
    }

    private void addInfoRow(JPanel panel, GridBagConstraints gbc, int row, String labelText, String valueText) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.0;
        gbc.fill = GridBagConstraints.NONE;
        JLabel keyLabel = new JLabel(labelText);
        keyLabel.setFont(keyLabel.getFont().deriveFont(Font.BOLD));
        panel.add(keyLabel, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        panel.add(new JLabel(valueText), gbc);
    }

    private JPanel buildFacilitiesSection() {
        JPanel sectionPanel = new JPanel(new BorderLayout(0, 4));
        JLabel headingLabel = new JLabel("Facilities");
        headingLabel.setFont(headingLabel.getFont().deriveFont(Font.BOLD, 14f));
        sectionPanel.add(headingLabel, BorderLayout.NORTH);

        String facilitiesText;
        List<Facility> facilities = property.getFacilities();
        if (facilities == null || facilities.isEmpty()) {
            facilitiesText = "No facilities listed.";
        } else {
            List<String> names = new ArrayList<>();
            for (Facility facility : facilities) {
                if (facility != null && facility.getFacilityName() != null && !facility.getFacilityName().isBlank()) {
                    names.add(facility.getFacilityName());
                }
            }
            facilitiesText = names.isEmpty() ? "No facilities listed." : String.join(", ", names);
        }

        JTextArea facilitiesArea = new JTextArea(facilitiesText);
        facilitiesArea.setEditable(false);
        facilitiesArea.setLineWrap(true);
        facilitiesArea.setWrapStyleWord(true);
        facilitiesArea.setOpaque(false);
        facilitiesArea.setBorder(BorderFactory.createEmptyBorder());
        sectionPanel.add(facilitiesArea, BorderLayout.CENTER);
        return sectionPanel;
    }

    private JPanel buildPhotosSection() {
        JPanel sectionPanel = new JPanel(new BorderLayout(0, 6));
        JLabel headingLabel = new JLabel("Photos");
        headingLabel.setFont(headingLabel.getFont().deriveFont(Font.BOLD, 14f));
        sectionPanel.add(headingLabel, BorderLayout.NORTH);

        JPanel photosGridPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        List<PropertyPhoto> orderedPhotos = new ArrayList<>();
        if (property.getPhotos() != null) {
            for (PropertyPhoto photo : property.getPhotos()) {
                if (photo != null && photo.isCover()) {
                    orderedPhotos.add(photo);
                }
            }
            for (PropertyPhoto photo : property.getPhotos()) {
                if (photo != null && !photo.isCover()) {
                    orderedPhotos.add(photo);
                }
            }
        }

        if (orderedPhotos.isEmpty()) {
            photosGridPanel.add(new JLabel("No photos available."));
        } else {
            for (PropertyPhoto photo : orderedPhotos) {
                photosGridPanel.add(buildPhotoCard(photo.getPhotoUrl()));
            }
        }

        sectionPanel.add(photosGridPanel, BorderLayout.CENTER);
        return sectionPanel;
    }

    private JPanel buildPhotoCard(String photoUrl) {
        JPanel cardPanel = new JPanel(new BorderLayout(0, 4));
        ImageIcon scaledIcon = loadScaledImage(photoUrl);

        if (scaledIcon != null) {
            JLabel imageLabel = new JLabel(scaledIcon);
            imageLabel.setPreferredSize(new Dimension(PHOTO_WIDTH, PHOTO_HEIGHT));
            imageLabel.setBorder(BorderFactory.createLineBorder(Color.GRAY));
            cardPanel.add(imageLabel, BorderLayout.CENTER);
        } else {
            JLabel placeholderLabel = new JLabel("Photo not available", SwingConstants.CENTER);
            placeholderLabel.setPreferredSize(new Dimension(PHOTO_WIDTH, PHOTO_HEIGHT));
            placeholderLabel.setOpaque(true);
            placeholderLabel.setBackground(Color.LIGHT_GRAY);
            placeholderLabel.setBorder(BorderFactory.createLineBorder(Color.GRAY));
            cardPanel.add(placeholderLabel, BorderLayout.CENTER);

            JLabel urlLabel = new JLabel(safeText(photoUrl));
            urlLabel.setFont(urlLabel.getFont().deriveFont(10f));
            urlLabel.setPreferredSize(new Dimension(PHOTO_WIDTH, 18));
            urlLabel.setToolTipText(safeText(photoUrl));
            cardPanel.add(urlLabel, BorderLayout.SOUTH);
        }

        return cardPanel;
    }

    private ImageIcon loadScaledImage(String photoUrl) {
        if (photoUrl == null || photoUrl.trim().isEmpty()) {
            return null;
        }
        try {
            String trimmed = photoUrl.trim();
            ImageIcon rawIcon;
            if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                rawIcon = new ImageIcon(new URL(trimmed));
            } else {
                File file = new File(trimmed);
                if (!file.isFile()) {
                    return null;
                }
                rawIcon = new ImageIcon(file.getAbsolutePath());
            }
            if (rawIcon.getImageLoadStatus() != MediaTracker.COMPLETE
                    || rawIcon.getIconWidth() <= 0
                    || rawIcon.getIconHeight() <= 0) {
                return null;
            }
            Image scaled = rawIcon.getImage().getScaledInstance(PHOTO_WIDTH, PHOTO_HEIGHT, Image.SCALE_SMOOTH);
            return new ImageIcon(scaled);
        } catch (Exception ex) {
            return null;
        }
    }

    private JPanel buildAvailabilitySection(List<UnavailablePeriod> blockedPeriods, List<Booking> confirmedBookings) {
        JPanel sectionPanel = new JPanel(new BorderLayout(0, 6));
        JLabel headingLabel = new JLabel("Unavailable dates");
        headingLabel.setFont(headingLabel.getFont().deriveFont(Font.BOLD, 14f));
        sectionPanel.add(headingLabel, BorderLayout.NORTH);

        unavailableListModel = new DefaultListModel<>();
        populateUnavailableDates(blockedPeriods, confirmedBookings);

        JList<String> unavailableList = new JList<>(unavailableListModel);
        unavailableList.setVisibleRowCount(5);
        JScrollPane listScrollPane = new JScrollPane(unavailableList);
        listScrollPane.setPreferredSize(new Dimension(720, 110));
        sectionPanel.add(listScrollPane, BorderLayout.CENTER);

        return sectionPanel;
    }

    private void populateUnavailableDates(List<UnavailablePeriod> blockedPeriods, List<Booking> confirmedBookings) {
        unavailableListModel.clear();
        List<UnavailableEntry> entries = new ArrayList<>();

        if (blockedPeriods != null) {
            for (UnavailablePeriod period : blockedPeriods) {
                if (period != null && period.getStartDate() != null && period.getEndDate() != null) {
                    String reason = period.getReason();
                    String suffix = (reason != null && !reason.isBlank()) ? " (" + reason.trim() + ")" : "";
                    String line = period.getStartDate().toString() + " to " + period.getEndDate().toString() + suffix;
                    entries.add(new UnavailableEntry(period.getStartDate(), line));
                }
            }
        }

        if (confirmedBookings != null) {
            for (Booking booking : confirmedBookings) {
                if (booking != null && booking.getCheckInDate() != null && booking.getCheckOutDate() != null) {
                    String line = booking.getCheckInDate().toString() + " to "
                            + booking.getCheckOutDate().toString() + " (Booked)";
                    entries.add(new UnavailableEntry(booking.getCheckInDate(), line));
                }
            }
        }

        entries.sort(Comparator.comparing(entry -> entry.startDate));
        if (entries.isEmpty()) {
            unavailableListModel.addElement("No unavailable dates.");
        } else {
            for (UnavailableEntry entry : entries) {
                unavailableListModel.addElement(entry.text);
            }
        }
    }

    private void openBookingDialog() {
        try {
            new BookingDialog(this, property).setVisible(true);
            List<UnavailablePeriod> blockedPeriods = propertyService.getBlockedPeriods(propertyId);
            List<Booking> confirmedBookings = bookingService.getConfirmedBookings(propertyId);
            populateUnavailableDates(blockedPeriods, confirmedBookings);
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private void openReportDialog() {
        try {
            new ReportDialog(this, reportService, ReportItemType.PROPERTY, propertyId).setVisible(true);
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private static String formatMoney(BigDecimal amount) {
        return amount == null ? "LKR 0.00" : String.format("LKR %,.2f", amount);
    }

    private static String safeText(String value) {
        return value == null ? "" : value;
    }

    private static final class UnavailableEntry {
        private final LocalDate startDate;
        private final String text;

        private UnavailableEntry(LocalDate startDate, String text) {
            this.startDate = startDate;
            this.text = text;
        }
    }
}
