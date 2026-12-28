package gobeyond.ui;

import gobeyond.*;
import java.awt.Font;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.LocalDate;
import javax.swing.*;

/** Starts the desktop application and loads the local catalog. */
public final class BookingApp {
    private static final Path DATA_FILE = Paths.get("go-beyond.tsv");
    private BookingApp() { }

    /** @param args optional data file path for an isolated session */
    public static void main(String[] args) {
        Path file = args.length == 0 ? DATA_FILE : Paths.get(args[0]);
        SwingUtilities.invokeLater(() -> {
            for (String key : new String[]{"Label","TextField","Button","ComboBox","TextArea","Table","TableHeader"})
                UIManager.put(key + ".font", new Font("SansSerif", Font.PLAIN, 14));
            BookingSystem system = new BookingSystem();
            try {
                if (Files.notExists(file)) seed(system);
                else system.load(file);
                new MainFrame(system, file).setVisible(true);
            } catch (BookingException ex) {
                JOptionPane.showMessageDialog(null, ex.getMessage() + "\nPreserve or repair " + file.toAbsolutePath()
                    + " before restarting.", "Unable to open catalog", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    static void seed(BookingSystem system) {
        sample(system, "Bus", "Ankara", "Istanbul", "Atlas Road", 1, 8, 335, 18, "520", "Window seat");
        sample(system, "Train", "Ankara", "Istanbul", "Bir Rail", 1, 10, 255, 9, "790", "Quiet coach");
        sample(system, "Flight", "Ankara", "Istanbul", "Cobalt Air", 1, 14, 70, 6, "1275", "Cabin bag");
        sample(system, "Bus", "Izmir", "Antalya", "Aegean Bus", 2, 7, 390, 1, "635", "Express");
        sample(system, "Train", "Istanbul", "Eskişehir", "Bir Rail", 3, 16, 180, 12, "455", "Standard");
        sample(system, "Flight", "Antalya", "Izmir", "Sunrise Air", 4, 9, 65, 4, "1190", "Checked bag");
    }

    private static void sample(BookingSystem system, String mode, String from, String to,
            String company, int day, int hour, int minutes, int seats, String price, String option) {
        system.addTrip(mode, new TripSpec(from, to, company, LocalDate.now().plusDays(day).atTime(hour, 0),
            minutes, seats, new BigDecimal(price), option));
    }
}
