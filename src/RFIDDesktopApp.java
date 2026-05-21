import com.hbgadget.rfid.ui.MainFrame;

import javax.swing.SwingUtilities;

public class RFIDDesktopApp {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}
