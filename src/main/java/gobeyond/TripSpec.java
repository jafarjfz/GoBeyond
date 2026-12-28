package gobeyond;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Locale;

/** Validated, immutable departure data. Capacity includes reserved seats. */
public final class TripSpec {
    /** Minute precision, local time at origin. */
    public static final DateTimeFormatter FORMAT = DateTimeFormatter
        .ofPattern("uuuu-MM-dd HH:mm", Locale.ROOT).withResolverStyle(ResolverStyle.STRICT);
    /** Origin city. */
    public final String origin;
    /** Arrival city. */
    public final String destination;
    /** Operating company. */
    public final String company;
    /** Service option included in the base fare. */
    public final String option;
    /** Scheduled departure. */
    public final LocalDateTime departure;
    /** Journey length. */
    public final int minutes;
    /** Total seats. */
    public final int capacity;
    /** Base fare in Turkish lira. */
    public final BigDecimal baseFare;

    /** Creates a specification without requiring that historical departures are future dates.
     * @param origin starting city
     * @param destination different ending city
     * @param company operator
     * @param departure local date and time to the minute
     * @param minutes positive duration
     * @param capacity total seats
     * @param baseFare nonnegative amount with up to two decimal places
     * @param option service description
     * @throws BookingException for invalid fields
     */
    public TripSpec(String origin, String destination, String company, LocalDateTime departure,
                    int minutes, int capacity, BigDecimal baseFare, String option) {
        this.origin = text(origin, "Origin");
        this.destination = text(destination, "Destination");
        this.company = text(company, "Company");
        this.option = text(option, "Option");
        if (this.origin.equalsIgnoreCase(this.destination))
            throw new BookingException("Choose two different cities.");
        if (departure == null || departure.getSecond() != 0 || departure.getNano() != 0
                || departure.getYear() < 1 || departure.getYear() > 9999)
            throw new BookingException("Enter a date and time to the minute.");
        if (minutes < 1 || minutes > 43200) throw new BookingException("Enter 1 to 43200 minutes.");
        if (capacity < 1 || capacity > 10000) throw new BookingException("Enter 1 to 10000 seats.");
        if (baseFare == null || baseFare.scale() < 0 || baseFare.scale() > 2
                || baseFare.signum() < 0 || baseFare.compareTo(new BigDecimal("9999999.99")) > 0)
            throw new BookingException("Enter a fare from 0 to 9999999.99 with up to two decimals.");
        this.departure = departure;
        this.minutes = minutes;
        this.capacity = capacity;
        this.baseFare = baseFare.setScale(2);
    }

    static String text(String value, String label) {
        if (value == null || value.trim().isEmpty() || value.length() > 80
                || value.codePoints().allMatch(Character::isSpaceChar)
                || value.codePoints().anyMatch(Character::isISOControl))
            throw new BookingException(label + " must contain 1 to 80 printable characters.");
        return value.trim();
    }

    boolean sameService(TripSpec other) {
        return origin.equals(other.origin) && destination.equals(other.destination)
            && company.equals(other.company) && departure.equals(other.departure)
            && minutes == other.minutes && option.equals(other.option);
    }
}
