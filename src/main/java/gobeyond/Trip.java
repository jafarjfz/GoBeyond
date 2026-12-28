package gobeyond;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** A departure identified by a stable catalog number across all modes. */
public abstract class Trip {
    /** Unique identifier in this catalog. */
    public final int id;
    private TripSpec spec;
    private int reserved;

    /** @param id positive catalog number
     * @param spec validated service data
     */
    protected Trip(int id, TripSpec spec) {
        if (id <= 0 || spec == null) throw new BookingException("Invalid trip ID or details.");
        this.id = id;
        this.spec = spec;
    }

    /** @return fare for one passenger including the mode adjustment */
    public abstract BigDecimal calculatePrice();

    /** @return transport mode label */
    public abstract String transportType();

    /** @return current departure details */
    public final TripSpec details() { return spec; }

    /** @return number of seats still available */
    public final int getSeatsLeft() { return spec.capacity - reserved; }

    /** @param factor fare multiplier
     * @return adjusted amount rounded once to two decimals
     */
    protected final BigDecimal adjusted(String factor) {
        return spec.baseFare.multiply(new BigDecimal(factor)).setScale(2, RoundingMode.HALF_UP);
    }

    void reserveSeat() {
        if (getSeatsLeft() == 0) throw new BookingException("This trip is sold out.");
        reserved++;
    }

    void update(TripSpec next) {
        if (next == null) throw new BookingException("Enter trip details.");
        if (next.capacity < reserved) throw new BookingException("Capacity is below the reserved count.");
        if (reserved > 0 && !spec.sameService(next))
            throw new BookingException("Only fare and capacity can change after a reservation.");
        spec = next;
    }

    @Override public final boolean equals(Object other) {
        return other instanceof Trip && id == ((Trip) other).id;
    }
    @Override public final int hashCode() { return Integer.hashCode(id); }
    @Override public final String toString() {
        return "#" + id + "  " + spec.origin + " → " + spec.destination + "  •  "
            + transportType() + " / " + spec.company + "  •  " + calculatePrice() + " TRY";
    }
}
