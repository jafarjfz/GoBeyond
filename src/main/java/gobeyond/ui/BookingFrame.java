package gobeyond.ui;

import gobeyond.*;
import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import static gobeyond.ui.View.*;

/** One-seat checkout. The parent is disabled while the displayed quote is open. */
public final class BookingFrame extends JFrame {
    private static final long serialVersionUID = 1L;
    private final BookingSystem system;
    private final JTextField name = new JTextField();
    private final Trip trip;

    /** @param parent main window
     * @param system shared service
     * @param trip selected departure
     */
    public BookingFrame(MainFrame parent, BookingSystem system, Trip trip) {
        super("Go Beyond  /  Reserve a seat");
        this.system = system;
        this.trip = trip;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel body = panel(new BorderLayout(0,16), Color.WHITE, 24, 24);
        body.add(label("Reserve one seat", 22, NAVY), BorderLayout.NORTH);
        JTextArea quote = details();
        quote.setText(trip + "\n" + trip.details().departure.format(TripSpec.FORMAT)
            + "    •    " + trip.details().option);
        quote.setCaretPosition(0);
        body.add(new JScrollPane(quote));
        JPanel form = panel(new GridLayout(3,1,0,6), Color.WHITE, 0, 0);
        form.add(label("Passenger name", 14, NAVY));
        form.add(name);
        JButton confirm = button("Confirm  •  " + trip.calculatePrice() + " TRY", TEAL, this::onConfirm);
        form.add(confirm);
        body.add(form, BorderLayout.SOUTH);
        setContentPane(body);
        getRootPane().setDefaultButton(confirm);
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(parent);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) {
                parent.setEnabled(true);
                parent.toFront();
            }
        });
        parent.setEnabled(false);
    }

    private void onConfirm() {
        try {
            int id = system.bookTrip(trip.id, new Customer(name.getText()));
            JTextArea receipt = details();
            receipt.setText(system.bookingDetails(id).toString());
            JOptionPane.showMessageDialog(this, new JScrollPane(receipt), "Reservation confirmed",
                JOptionPane.INFORMATION_MESSAGE);
            dispose();
        } catch (BookingException e) { error(this, e.getMessage()); }
    }
}
