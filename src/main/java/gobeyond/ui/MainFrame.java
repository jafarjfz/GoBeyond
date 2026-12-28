package gobeyond.ui;

import gobeyond.*;
import java.awt.*;
import java.awt.event.*;
import java.nio.file.Path;
import java.time.LocalDateTime;
import javax.swing.*;
import javax.swing.table.*;
import static gobeyond.ui.View.*;

/** Catalog, search and reservations view. Reads detached arrays through BookingSystem. */
public final class MainFrame extends JFrame implements BookingListener {
    private static final long serialVersionUID = 1L;
    private final BookingSystem system;
    private final Path file;
    private final JTextField from = new JTextField(10);
    private final JTextField to = new JTextField(10);
    private final JComboBox<String> mode = new JComboBox<>(new String[]{"All","Bus","Train","Flight"});
    private final JLabel heading = label("Departures", 22, NAVY);
    private final JLabel status = label("", 13, TEAL);
    private final JLabel saved = label("", 13, Color.WHITE);
    private final JTextArea detail = details();
    private final JTable table = new JTable();
    private final JButton edit = button("Edit", PALE, this::editTrip);
    private final JButton delete = button("Delete", PALE, this::deleteTrip);
    private final JButton reserve = button("Reserve seat", TEAL, this::reserve);
    private boolean bookings;
    private boolean filtered;

    /** @param system shared service
     * @param file current data path
     */
    public MainFrame(BookingSystem system, Path file) {
        super("Go Beyond   /   Booking desk");
        this.system = system;
        this.file = file;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { closeDesk(); }
        });
        JPanel base = panel(new BorderLayout(), PALE, 0, 0);
        JPanel header = panel(new BorderLayout(), NAVY, 12, 22);
        header.add(label("GO  BEYOND     /     Booking desk", 20, Color.WHITE), BorderLayout.WEST);
        JPanel tools = panel(new FlowLayout(FlowLayout.RIGHT, 8, 0), NAVY, 0, 0);
        tools.add(saved);
        tools.add(button("Load", PALE, this::load));
        tools.add(button("Save", TEAL, this::save));
        header.add(tools, BorderLayout.EAST);
        base.add(header, BorderLayout.NORTH);
        JPanel center = panel(new BorderLayout(0, 12), PALE, 16, 22);
        JPanel filters = panel(new FlowLayout(FlowLayout.LEFT, 9, 2), Color.WHITE, 10, 6);
        filters.add(new JLabel("From"));
        filters.add(from);
        filters.add(new JLabel("To"));
        filters.add(to);
        filters.add(mode);
        filters.add(button("Search available", TEAL, this::search));
        filters.add(button("Display all", PALE, this::all));
        filters.add(button("Bookings", PALE, this::showBookings));
        from.addActionListener(e -> search());
        to.addActionListener(e -> search());
        center.add(filters, BorderLayout.NORTH);
        JPanel board = panel(new BorderLayout(0,10), Color.WHITE, 14, 16);
        JPanel bar = panel(new BorderLayout(), Color.WHITE, 0, 0);
        bar.add(heading, BorderLayout.WEST);
        JPanel actions = panel(new FlowLayout(FlowLayout.RIGHT, 6, 0), Color.WHITE, 0, 0);
        actions.add(button("+ Add trip", NAVY, () -> TripEditor.open(this, system, null)));
        actions.add(edit);
        actions.add(delete);
        actions.add(reserve);
        bar.add(actions, BorderLayout.EAST);
        board.add(bar, BorderLayout.NORTH);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(37);
        DefaultTableCellRenderer cells = new DefaultTableCellRenderer();
        cells.putClientProperty("html.disable", Boolean.TRUE);
        cells.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
        table.setDefaultRenderer(Object.class, cells);
        table.setShowVerticalLines(false);
        table.setGridColor(PALE);
        table.setForeground(NAVY);
        table.setSelectionBackground(new Color(208, 241, 234));
        table.setSelectionForeground(NAVY);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, 32));
        table.getTableHeader().setBackground(PALE);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) selection();
        });
        JScrollPane scroll = new JScrollPane(table);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.setBorder(BorderFactory.createLineBorder(PALE));
        board.add(scroll);
        JPanel summary = panel(new BorderLayout(20, 0), Color.WHITE, 4, 0);
        JScrollPane notes = new JScrollPane(detail);
        notes.setBorder(null);
        summary.add(notes);
        JPanel amount = panel(new GridLayout(2,1,0,4), PALE, 8, 16);
        JLabel revenue = label("All reservations", 14, NAVY);
        amount.add(revenue);
        amount.add(button("Calculate revenue", NAVY, () ->
            revenue.setText(system.calculateRevenue().toPlainString() + " TRY")));
        summary.add(amount, BorderLayout.EAST);
        board.add(summary, BorderLayout.SOUTH);
        center.add(board);
        status.setText("Select a departure to reserve one seat. Prices include fare adjustments.");
        center.add(status, BorderLayout.SOUTH);
        base.add(center);
        setContentPane(base);
        system.addListener(this);
        system.addListener((action, id) -> revenue.setText("All reservations"));
        refresh();
        setMinimumSize(new Dimension(980, 590));
        setSize(1110, 705);
        setLocationRelativeTo(null);
    }

    private void editTrip() { TripEditor.open(this, system, selected()); }

    private void search() {
        bookings = false;
        filtered = true;
        refresh();
        status.setText("Showing future trips with seats, lowest price first.");
    }

    private void all() {
        bookings = filtered = false;
        from.setText("");
        to.setText("");
        mode.setSelectedIndex(0);
        refresh();
        status.setText("All departures, including sold-out and past trips.");
    }

    private void showBookings() {
        bookings = true;
        filtered = false;
        refresh();
        status.setText("Select a booking to see its receipt.");
    }

    private void refresh() {
        table.clearSelection();
        saved.setText(system.isDirty() ? "Unsaved changes   " : "Saved   ");
        String[] columns = bookings
            ? new String[]{"Booking","Passenger","Trip","Route","Departure","Paid (TRY)"}
            : new String[]{"ID","Mode","Route","Company","Departure","Minutes","Seats left","Fare (TRY)"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            private static final long serialVersionUID = 1L;
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        if (bookings) {
            for (Booking b : system.displayBookings()) {
                TripSpec s = b.trip.details();
                model.addRow(new Object[]{b.id, b.customer.name, b.trip.id, s.origin + " → " + s.destination,
                    s.departure.format(TripSpec.FORMAT), b.paidFare});
            }
        } else {
            Trip[] rows = filtered ? system.searchTrips(from.getText(), to.getText(),
                (String)mode.getSelectedItem()) : system.displayTrips();
            for (Trip t : rows) {
                TripSpec s = t.details();
                model.addRow(new Object[]{t.id, t.transportType(), s.origin + " → " + s.destination,
                    s.company, s.departure.format(TripSpec.FORMAT), s.minutes, t.getSeatsLeft(), t.calculatePrice()});
            }
        }
        heading.setText((bookings ? "Bookings" : filtered ? "Available" : "Departures") + "   /   " + model.getRowCount());
        table.setModel(model);
        int[] widths = bookings ? new int[]{85,160,55,230,175,100} : new int[]{44,80,215,135,162,76,86,96};
        for (int i=0; i<widths.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        if (table.getRowCount() > 0) table.setRowSelectionInterval(0,0);
        else selection();
    }

    private int selectedId() { return (Integer)table.getValueAt(table.getSelectedRow(), 0); }
    private Trip selected() { return system.trip(selectedId()); }

    private void selection() {
        boolean chosen = table.getSelectedRow() >= 0;
        edit.setEnabled(chosen && !bookings);
        delete.setEnabled(chosen && !bookings);
        reserve.setEnabled(false);
        if (!chosen) detail.setText(bookings ? "No reservation selected." : "No departure selected. Try Display all or add a trip.");
        else if (bookings) detail.setText(system.bookingDetails(selectedId()).toString());
        else {
            Trip t = selected();
            TripSpec s = t.details();
            boolean past = !s.departure.isAfter(LocalDateTime.now());
            reserve.setEnabled(!past && t.getSeatsLeft() > 0);
            edit.setEnabled(!past);
            detail.setText(t + "\n" + s.departure.format(TripSpec.FORMAT) + "    •    " + s.minutes
                + " minutes    •    " + s.option + "\n" + (past ? "Departed" : t.getSeatsLeft() == 0
                ? "Sold out" : t.getSeatsLeft() + " of " + s.capacity + " seats available"));
        }
        detail.setCaretPosition(0);
    }

    private void reserve() { new BookingFrame(this, system, selected()).setVisible(true); }

    private void deleteTrip() {
        int id = selectedId();
        if (JOptionPane.showConfirmDialog(this, "Delete trip #" + id + "?", "Delete trip",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            try { system.deleteTrip(id); }
            catch (BookingException e) { error(this, e.getMessage()); }
        }
    }

    private boolean save() {
        try { system.save(file); return true; }
        catch (BookingException e) { error(this, e.getMessage()); return false; }
    }

    private void load() {
        if (system.isDirty() && JOptionPane.showConfirmDialog(this, "Replace unsaved changes with the saved file?",
                "Load", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try { system.load(file); }
        catch (BookingException e) { error(this, e.getMessage()); }
    }

    private void closeDesk() {
        if (system.isDirty()) {
            int choice = JOptionPane.showConfirmDialog(this, "Save changes before closing?",
                "Go Beyond", JOptionPane.YES_NO_CANCEL_OPTION);
            if (choice != JOptionPane.NO_OPTION && (choice != JOptionPane.YES_OPTION || !save())) return;
        }
        dispose();
    }

    @Override public void onChange(String action, int id) {
        if (action.equals("Added trip") || action.equals("Loaded")) all();
        else if (action.equals("Reserved")) showBookings();
        else refresh();
        if (id > 0 && !action.equals("Deleted trip")) {
            for (int i=0; i<table.getRowCount(); i++) if ((Integer)table.getValueAt(i,0) == id) {
                table.setRowSelectionInterval(i,i);
                table.scrollRectToVisible(table.getCellRect(i,0,true));
                break;
            }
        }
        status.setText(action + (id > 0 ? " #" + id : "  •  " + file.toAbsolutePath()));
    }
}
