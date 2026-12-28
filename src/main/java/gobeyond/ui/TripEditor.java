package gobeyond.ui;

import gobeyond.*;
import java.awt.*;
import java.math.BigDecimal;
import java.time.*;
import javax.swing.*;
import static gobeyond.ui.View.*;

/** Add and edit form. Business rules remain in the service and value objects. */
final class TripEditor {
    private TripEditor() { }

    static void open(Component owner, BookingSystem system, Trip trip) {
        TripSpec s = trip == null ? null : trip.details();
        JComboBox<String> mode = new JComboBox<>(new String[]{"Bus","Train","Flight"});
        if (trip != null) {
            mode.setSelectedItem(trip.transportType());
            mode.setEnabled(false);
        }
        JTextField from = new JTextField(s == null ? "" : s.origin, 21);
        JTextField to = new JTextField(s == null ? "" : s.destination);
        JTextField company = new JTextField(s == null ? "" : s.company);
        JTextField when = new JTextField((s == null ? LocalDate.now().plusDays(1).atTime(10,0)
            : s.departure).format(TripSpec.FORMAT));
        JTextField minutes = new JTextField(s == null ? "60" : String.valueOf(s.minutes));
        JTextField capacity = new JTextField(s == null ? "20" : String.valueOf(s.capacity));
        JTextField price = new JTextField(s == null ? "" : s.baseFare.toPlainString());
        JTextField option = new JTextField(s == null ? "Standard" : s.option);
        if (trip != null && trip.getSeatsLeft() < s.capacity) {
            for (JTextField field : new JTextField[]{from, to, company, when, minutes, option}) {
                field.setEditable(false);
            }
        }

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));
        addRow(form, "Transport", mode);
        addRow(form, "Origin", from);
        addRow(form, "Destination", to);
        addRow(form, "Company", company);
        addRow(form, "Date (yyyy-MM-dd HH:mm)", when);
        addRow(form, "Duration (minutes)", minutes);
        addRow(form, "Capacity (total seats)", capacity);
        addRow(form, "Base fare (TRY)", price);
        addRow(form, "Service option", option);
        addRow(form, "Fare adjustments", new JLabel("Bus 0%   Train −5%   Flight +12%"));

        while (JOptionPane.showConfirmDialog(owner, form, trip == null ? "Add trip" : "Edit trip #" + trip.id,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                String amount = price.getText().trim();
                if (!amount.matches("[0-9]{1,7}(\\.[0-9]{1,2})?"))
                    throw new BookingException("Enter a base fare such as 550.00.");
                TripSpec value = new TripSpec(from.getText(), to.getText(), company.getText(),
                    LocalDateTime.parse(when.getText().trim(), TripSpec.FORMAT),
                    Integer.parseInt(minutes.getText().trim()), Integer.parseInt(capacity.getText().trim()),
                    new BigDecimal(amount), option.getText());
                if (trip == null) {
                    system.addTrip((String) mode.getSelectedItem(), value);
                } else {
                    system.updateTrip(trip.id, value);
                }
                return;
            } catch (NumberFormatException e) {
                error(owner, "Use whole numbers for duration and capacity.");
            } catch (DateTimeException e) {
                error(owner, "Enter a valid date and time as yyyy-MM-dd HH:mm.");
            } catch (BookingException e) {
                error(owner, e.getMessage());
            }
        }
    }

    private static void addRow(JPanel form, String label, JComponent field) {
        JLabel caption = new JLabel(label);
        caption.setLabelFor(field);
        form.add(caption);
        form.add(field);
    }
}
