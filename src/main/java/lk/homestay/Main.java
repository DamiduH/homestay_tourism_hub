package lk.homestay;

import lk.homestay.service.BookingService;
import lk.homestay.ui.LoginFrame;
import lk.homestay.ui.UiUtil;

import javax.swing.SwingUtilities;

/** App entry point: completes past bookings once, then opens the login screen. */
public class Main {
    public static void main(String[] args) {
        try {
            new BookingService().completePastBookings();
        } catch (Exception e) {
            // The daily database event does the same job, so the app still starts.
        }
        SwingUtilities.invokeLater(() -> {
            try {
                new LoginFrame().setVisible(true);
            } catch (Exception e) {
                UiUtil.handle(null, e);
            }
        });
    }
}
