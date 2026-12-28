package gobeyond;

import java.math.BigDecimal;

/** A confirmed passenger and the fare actually paid, independent of later price edits. */
public final class Booking {
    /** Reservation number. */
    public final int id;
    /** Referenced catalog departure. */
    public final Trip trip;
    /** Named passenger. */
    public final Customer customer;
    /** Historical price. */
    public final BigDecimal paidFare;

    Booking(int id, Trip trip, Customer customer, BigDecimal paidFare) {
        if (id <= 0 || trip == null || customer == null || paidFare == null
                || paidFare.signum() < 0 || paidFare.scale() != 2
                || paidFare.compareTo(new BigDecimal("11199999.99")) > 0)
            throw new BookingException("Invalid reservation data.");
        this.id = id;
        this.trip = trip;
        this.customer = customer;
        this.paidFare = paidFare;
    }

    @Override public String toString() {
        TripSpec s = trip.details();
        return "Reservation #" + id + "    •    " + customer + "\n"
            + s.origin + " → " + s.destination + "    /    " + s.departure.format(TripSpec.FORMAT)
            + "\n" + trip.transportType() + " #" + trip.id + "    •    " + s.company
            + "    •    " + s.option + "\nPaid " + paidFare + " TRY";
    }
}
