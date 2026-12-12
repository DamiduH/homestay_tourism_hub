package lk.homestay.ui.host;

import lk.homestay.model.Property;
import lk.homestay.service.PropertyService;
import lk.homestay.ui.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class HostBookingsPanel extends JPanel {
    private static final int COL_BOOKING_ID = 0;
    private static final int COL_PROPERTY = 1;
    private static final int COL_GUEST = 2;
    private static final int COL_CHECK_IN = 3;
    private static final int COL_CHECK_OUT = 4;
    private static final int COL_GUESTS = 5;
    private static final int COL_TOTAL = 6;
    private static final int COL_STATUS = 7;

    private static final String ALL_PROPERTIES_LABEL = "All my properties";

    private final PropertyService propertyService;
    private final JComboBox<PropertyFilterItem> propertyFilterCombo;
    private final JLabel emptyStateLabel;
    private final DefaultTableModel tableModel;
    private final JTable bookingsTable;

    private final JButton confirmButton;
    private final JButton cancelButton;
    private final JButton refreshButton;

    private final Map<Integer, String> propertyNamesById = new LinkedHashMap<>();
    private final List<BookingRowData> currentBookings = new ArrayList<>();

    private static final class PropertyFilterItem {
        final Integer propertyId;
        final String label;

        PropertyFilterItem(Integer propertyId, String label) {
            this.propertyId = propertyId;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static final class BookingRowData {
        final int bookingId;
        final int propertyId;
        final String propertyName;
        final String guestName;
        final String checkIn;
        final String checkOut;
        final int guestsCount;
        final BigDecimal totalPrice;
        final String status;

        BookingRowData(int bookingId,
                       int propertyId,
                       String propertyName,
                       String guestName,
                       String checkIn,
                       String checkOut,
                       int guestsCount,
                       BigDecimal totalPrice,
                       String status) {
            this.bookingId = bookingId;
            this.propertyId = propertyId;
            this.propertyName = propertyName;
            this.guestName = guestName;
            this.checkIn = checkIn;
            this.checkOut = checkOut;
            this.guestsCount = guestsCount;
            this.totalPrice = totalPrice;
            this.status = status;
        }
    }

    public HostBookingsPanel() {
        this(new PropertyService());
    }

    public HostBookingsPanel(PropertyService propertyService) {
        this.propertyService = propertyService != null ? propertyService : new PropertyService();

        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel topPanel = new JPanel();
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.Y_AXIS));

        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actionBar.add(new JLabel("Property:"));

        propertyFilterCombo = new JComboBox<>();
        propertyFilterCombo.addItem(new PropertyFilterItem(null, ALL_PROPERTIES_LABEL));
        propertyFilterCombo.addActionListener(e -> reloadTableFromLoadedData());
        actionBar.add(propertyFilterCombo);

        confirmButton = new JButton("Confirm");
        cancelButton = new JButton("Cancel");
        refreshButton = new JButton("Refresh");

        actionBar.add(confirmButton);
        actionBar.add(cancelButton);
        actionBar.add(refreshButton);

        topPanel.add(actionBar);

        emptyStateLabel = new JLabel("No bookings found for your properties.");
        emptyStateLabel.setBorder(BorderFactory.createEmptyBorder(8, 4, 2, 4));
        emptyStateLabel.setVisible(false);
        topPanel.add(emptyStateLabel);

        add(topPanel, BorderLayout.NORTH);

        String[] columns = {
                "ID",
                "Property",
                "Guest",
                "Check-in",
                "Check-out",
                "Guests",
                "Total",
                "Status"
        };

        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        bookingsTable = new JTable(tableModel);
        bookingsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        bookingsTable.setRowHeight(24);
        hideIdColumn();

        add(new JScrollPane(bookingsTable), BorderLayout.CENTER);

        bookingsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateActionStates();
            }
        });

        confirmButton.addActionListener(e -> handleStatusAction("confirm", "Confirm booking #%d?", "Booking confirmed."));
        cancelButton.addActionListener(e -> handleStatusAction("cancel", "Cancel booking #%d?", "Booking cancelled."));
        refreshButton.addActionListener(e -> refresh());

        updateActionStates();
    }

    private void hideIdColumn() {
        TableColumnModel columnModel = bookingsTable.getColumnModel();
        if (columnModel.getColumnCount() > COL_BOOKING_ID) {
            columnModel.getColumn(COL_BOOKING_ID).setMinWidth(0);
            columnModel.getColumn(COL_BOOKING_ID).setMaxWidth(0);
            columnModel.getColumn(COL_BOOKING_ID).setPreferredWidth(0);
        }
    }

    public void refresh() {
        try {
            loadHostPropertyFilter();
            loadBookingsFromService();
            reloadTableFromLoadedData();
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private void loadHostPropertyFilter() throws Exception {
        PropertyFilterItem previousSelection = (PropertyFilterItem) propertyFilterCombo.getSelectedItem();
        Integer selectedId = previousSelection != null ? previousSelection.propertyId : null;

        propertyNamesById.clear();
        propertyFilterCombo.removeAllItems();
        propertyFilterCombo.addItem(new PropertyFilterItem(null, ALL_PROPERTIES_LABEL));

        List<Property> myProperties = propertyService.getMyProperties();
        if (myProperties != null) {
            for (Property p : myProperties) {
                if (p == null) {
                    continue;
                }
                String name = (p.getPropertyName() != null && !p.getPropertyName().isBlank())
                        ? p.getPropertyName()
                        : "Property #" + p.getPropertyId();
                propertyNamesById.put(p.getPropertyId(), name);
                PropertyFilterItem item = new PropertyFilterItem(p.getPropertyId(), name);
                propertyFilterCombo.addItem(item);
                if (selectedId != null && selectedId.equals(p.getPropertyId())) {
                    propertyFilterCombo.setSelectedItem(item);
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void loadBookingsFromService() throws Exception {
        currentBookings.clear();

        Class<?> serviceClass;
        try {
            serviceClass = Class.forName("lk.homestay.service.BookingService");
        } catch (ClassNotFoundException ex) {
            return;
        }

        Object serviceInstance = serviceClass.getConstructor().newInstance();
        List<?> rawBookings = invokeBookingsGetter(serviceClass, serviceInstance);
        if (rawBookings == null) {
            return;
        }

        for (Object item : rawBookings) {
            if (item == null) {
                continue;
            }
            BookingRowData row = mapBookingObject(item);
            if (row != null) {
                currentBookings.add(row);
            }
        }
    }

    private List<?> invokeBookingsGetter(Class<?> serviceClass, Object serviceInstance) throws Exception {
        String[] candidateMethods = {
                "getHostBookings",
                "getBookingsForHost",
                "getMyPropertyBookings",
                "getAllBookings"
        };
        for (String methodName : candidateMethods) {
            try {
                Method m = serviceClass.getMethod(methodName);
                Object result = m.invoke(serviceInstance);
                if (result instanceof List<?> list) {
                    return list;
                }
            } catch (NoSuchMethodException ignored) {
                // Try next method signature.
            } catch (java.lang.reflect.InvocationTargetException ex) {
                Throwable cause = ex.getCause();
                if (cause instanceof Exception exc) {
                    throw exc;
                }
                throw new Exception(cause);
            }
        }
        return null;
    }

    private BookingRowData mapBookingObject(Object booking) {
        int bookingId = intGetter(booking, 0, "getBookingId", "getId");
        int propertyId = intGetter(booking, 0, "getPropertyId");

        String propertyName = stringGetter(booking, "getPropertyName");
        if (propertyName == null || propertyName.isBlank()) {
            propertyName = propertyNamesById.getOrDefault(propertyId, "Property #" + propertyId);
        }

        String guestName = stringGetter(booking, "getGuestName", "getCustomerName", "getUserName");
        if (guestName == null || guestName.isBlank()) {
            int guestId = intGetter(booking, 0, "getGuestId", "getUserId");
            guestName = guestId > 0 ? "Guest #" + guestId : "Guest";
        }

        String checkIn = formatDateValue(objectGetter(booking, "getCheckInDate", "getStartDate", "getCheckIn"));
        String checkOut = formatDateValue(objectGetter(booking, "getCheckOutDate", "getEndDate", "getCheckOut"));
        int guestsCount = intGetter(booking, 1, "getGuestsCount", "getNumberOfGuests", "getGuests");

        Object totalObj = objectGetter(booking, "getTotalPrice", "getTotalAmount", "getAmount");
        BigDecimal totalPrice = BigDecimal.ZERO;
        if (totalObj instanceof BigDecimal bd) {
            totalPrice = bd;
        } else if (totalObj instanceof Number num) {
            totalPrice = BigDecimal.valueOf(num.doubleValue());
        }

        Object statusObj = objectGetter(booking, "getStatus", "getBookingStatus");
        String status = statusObj != null ? statusObj.toString() : "PENDING";

        return new BookingRowData(
                bookingId,
                propertyId,
                propertyName,
                guestName,
                checkIn,
                checkOut,
                guestsCount,
                totalPrice,
                status
        );
    }

    private void reloadTableFromLoadedData() {
        PropertyFilterItem selectedFilter = (PropertyFilterItem) propertyFilterCombo.getSelectedItem();
        Integer filterPropertyId = selectedFilter != null ? selectedFilter.propertyId : null;

        tableModel.setRowCount(0);
        int visibleRows = 0;

        for (BookingRowData b : currentBookings) {
            if (filterPropertyId != null && b.propertyId != filterPropertyId) {
                continue;
            }
            tableModel.addRow(new Object[]{
                    b.bookingId,
                    b.propertyName,
                    b.guestName,
                    b.checkIn,
                    b.checkOut,
                    b.guestsCount,
                    formatLkr(b.totalPrice),
                    b.status
            });
            visibleRows++;
        }

        emptyStateLabel.setVisible(visibleRows == 0);
        updateActionStates();
    }

    private BookingRowData getSelectedBooking() {
        int selectedRow = bookingsTable.getSelectedRow();
        if (selectedRow < 0) {
            UiUtil.showInfo(this, "Please select a booking first.");
            return null;
        }
        int modelRow = bookingsTable.convertRowIndexToModel(selectedRow);
        Object idObj = tableModel.getValueAt(modelRow, COL_BOOKING_ID);
        if (!(idObj instanceof Integer bookingId)) {
            UiUtil.showInfo(this, "Please select a booking first.");
            return null;
        }
        for (BookingRowData b : currentBookings) {
            if (b.bookingId == bookingId) {
                return b;
            }
        }
        UiUtil.showInfo(this, "Please select a booking first.");
        return null;
    }

    private void updateActionStates() {
        int selectedRow = bookingsTable.getSelectedRow();
        if (selectedRow < 0) {
            confirmButton.setEnabled(false);
            cancelButton.setEnabled(false);
            return;
        }
        int modelRow = bookingsTable.convertRowIndexToModel(selectedRow);
        String status = String.valueOf(tableModel.getValueAt(modelRow, COL_STATUS)).toUpperCase(Locale.ROOT);
        boolean isTerminal = status.contains("CANCEL") || status.contains("REJECT") || status.contains("COMPLETE");
        confirmButton.setEnabled(!status.contains("CONFIRM") && !isTerminal);
        cancelButton.setEnabled(!isTerminal);
    }

    private void handleStatusAction(String actionKind, String confirmPattern, String successMessage) {
        BookingRowData selected = getSelectedBooking();
        if (selected == null) {
            return;
        }
        try {
            boolean confirmed = UiUtil.confirm(this, String.format(confirmPattern, selected.bookingId));
            if (!confirmed) {
                return;
            }
            invokeBookingStatusChange(actionKind, selected.bookingId);
            UiUtil.showInfo(this, successMessage);
            refresh();
        } catch (Exception ex) {
            UiUtil.handle(this, ex);
        }
    }

    private void invokeBookingStatusChange(String actionKind, int bookingId) throws Exception {
        Class<?> serviceClass = Class.forName("lk.homestay.service.BookingService");
        Object serviceInstance = serviceClass.getConstructor().newInstance();

        String[] candidateMethods = "confirm".equals(actionKind)
                ? new String[]{"confirmBooking", "approveBooking", "updateBookingStatus"}
                : new String[]{"cancelBooking", "rejectBooking", "updateBookingStatus"};

        for (String methodName : candidateMethods) {
            try {
                if ("updateBookingStatus".equals(methodName)) {
                    for (Method m : serviceClass.getMethods()) {
                        if (m.getName().equals("updateBookingStatus") && m.getParameterCount() == 2) {
                            String targetStatus = "confirm".equals(actionKind) ? "CONFIRMED" : "CANCELLED";
                            m.invoke(serviceInstance, bookingId, targetStatus);
                            return;
                        }
                    }
                } else {
                    Method m = serviceClass.getMethod(methodName, int.class);
                    m.invoke(serviceInstance, bookingId);
                    return;
                }
            } catch (NoSuchMethodException ignored) {
                // Try next candidate.
            } catch (java.lang.reflect.InvocationTargetException ex) {
                Throwable cause = ex.getCause();
                if (cause instanceof Exception exc) {
                    throw exc;
                }
                throw new Exception(cause);
            }
        }

        throw new IllegalStateException("Booking status action '" + actionKind + "' is not available yet.");
    }

    private Object objectGetter(Object target, String... methodNames) {
        for (String name : methodNames) {
            try {
                Method m = target.getClass().getMethod(name);
                return m.invoke(target);
            } catch (Exception ignored) {
                // Try next getter name.
            }
        }
        return null;
    }

    private String stringGetter(Object target, String... methodNames) {
        Object val = objectGetter(target, methodNames);
        return val != null ? val.toString() : null;
    }

    private int intGetter(Object target, int defaultValue, String... methodNames) {
        Object val = objectGetter(target, methodNames);
        if (val instanceof Number num) {
            return num.intValue();
        }
        return defaultValue;
    }

    private String formatDateValue(Object dateObj) {
        if (dateObj == null) {
            return "";
        }
        if (dateObj instanceof LocalDate ld) {
            return ld.toString();
        }
        return dateObj.toString();
    }

    private String formatLkr(BigDecimal amount) {
        BigDecimal safe = amount != null ? amount : BigDecimal.ZERO;
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
        DecimalFormat formatter = new DecimalFormat("#,##0.00", symbols);
        return "LKR " + formatter.format(safe);
    }
}