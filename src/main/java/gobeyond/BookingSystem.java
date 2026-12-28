package gobeyond;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.logging.Logger;

/** Single-threaded booking service. Swing clients use the event thread. */
public final class BookingSystem {
    private static final Logger LOG = Logger.getLogger(BookingSystem.class.getName());
    private final Set<BookingListener> listeners = new LinkedHashSet<>();
    private final TextStore<Snapshot> store = new TextStore<>(new SnapshotCodec());
    private final Clock clock;
    private ArrayList<Trip> trips = new ArrayList<>();
    private ArrayList<Booking> bookings = new ArrayList<>();
    private int nextTripId = 1;
    private int nextBookingId = 1;
    private boolean dirty;

    /** Uses local wall time. */
    public BookingSystem() { this(Clock.systemDefaultZone()); }
    BookingSystem(Clock clock) { this.clock = clock; }

    /** @param listener observer to register once */
    public void addListener(BookingListener listener) { listeners.add(Objects.requireNonNull(listener)); }
    /** @param listener observer to detach */
    public void removeListener(BookingListener listener) { listeners.remove(listener); }

    private void changed(String action, int id) {
        dirty = true;
        notifyListeners(action, id);
    }

    private void notifyListeners(String action, int id) {
        // A view may unregister itself while handling this event.
        for (BookingListener listener : new ArrayList<>(listeners)) {
            try { listener.onChange(action, id); }
            catch (RuntimeException e) { LOG.warning("A view could not refresh after " + action); }
        }
    }

    static Trip create(int id, String mode, TripSpec spec) {
        if ("Flight".equals(mode)) return new Flight(id, spec);
        if ("Train".equals(mode)) return new TrainTrip(id, spec);
        if ("Bus".equals(mode)) return new BusTrip(id, spec);
        throw new BookingException("Choose Flight, Train or Bus.");
    }

    private void requireFutureDeparture(TripSpec spec) {
        if (spec == null || !spec.departure.isAfter(LocalDateTime.now(clock)))
            throw new BookingException("Choose a departure in the future.");
    }

    /** @return whether changes are pending */
    public boolean isDirty() { return dirty; }

    /** @param mode Flight, Bus or Train
     * @param spec departure
     * @return new trip number
     * @throws BookingException for an invalid mode or past departure
     */
    public int addTrip(String mode, TripSpec spec) {
        requireFutureDeparture(spec);
        if (nextTripId == Integer.MAX_VALUE) throw new BookingException("Trip IDs exhausted.");
        Trip t = create(nextTripId, mode, spec);
        trips.add(t);
        nextTripId++;
        changed("Added trip", t.id);
        return t.id;
    }

    /** @param id trip number
     * @return matching trip
     * @throws BookingException if missing
     */
    public Trip trip(int id) {
        for (Trip t : trips) if (t.id == id) return t;
        throw new BookingException("Trip #" + id + " does not exist.");
    }

    /** @param id existing departure
     * @param spec replacement details
     * @throws BookingException if the update would invalidate a reservation
     */
    public void updateTrip(int id, TripSpec spec) {
        Trip t = trip(id);
        requireFutureDeparture(t.details());
        requireFutureDeparture(spec);
        t.update(spec);
        changed("Updated trip", id);
    }

    /** @param id unreserved trip to remove
     * @throws BookingException for missing or referenced trips
     */
    @Audited
    public void deleteTrip(int id) {
        audited("deleteTrip", id, () -> {
            Trip t = trip(id);
            if (t.getSeatsLeft() != t.details().capacity)
                throw new BookingException("This trip has reservations and cannot be deleted.");
            trips.remove(t);
            changed("Deleted trip", id);
            return null;
        });
    }

    /** @param tripId departure to reserve
     * @param customer passenger
     * @return new reservation number
     * @throws BookingException if unavailable or invalid
     */
    @Audited
    public int bookTrip(int tripId, Customer customer) {
        return audited("bookTrip", tripId, () -> {
            Trip departure = trip(tripId);
            requireFutureDeparture(departure.details());
            if (nextBookingId == Integer.MAX_VALUE) {
                throw new BookingException("Booking IDs exhausted.");
            }

            // Validate the passenger before taking a seat or using a booking number.
            Booking booking = new Booking(nextBookingId, departure, customer, departure.calculatePrice());
            departure.reserveSeat();
            bookings.add(booking);
            nextBookingId++;
            changed("Reserved", booking.id);
            return booking.id;
        });
    }

    private static <T> T audited(String name, int tripId, Supplier<T> operation) {
        boolean enabled = Arrays.stream(BookingSystem.class.getDeclaredMethods())
            .anyMatch(m -> m.getName().equals(name) && m.isAnnotationPresent(Audited.class));
        boolean success = false;
        try {
            T value = operation.get();
            success = true;
            return value;
        } finally {
            if (enabled) LOG.info(name + " trip=" + tripId + (success ? " successful" : " rejected"));
        }
    }

    private static <T> List<T> select(List<T> data, Predicate<T> match) {
        List<T> found = new ArrayList<>();
        for (T item : data) if (match.test(item)) found.add(item);
        return found;
    }

    /** @return all trips sorted by payable fare, including past and full departures */
    public Trip[] displayTrips() { return sorted(new ArrayList<>(trips)); }

    private Trip[] sorted(List<Trip> trips) {
        trips.sort(new FareOrder());
        return trips.toArray(new Trip[0]);
    }

    /** Finds future departures with seats. Cities match case-insensitive substrings.
     * @param from origin or blank
     * @param to destination or blank
     * @param mode mode or All
     * @return available trips sorted by fare
     */
    public Trip[] searchTrips(String from, String to, String mode) {
        if (from == null || to == null || !Arrays.asList("All","Bus","Train","Flight").contains(mode))
            throw new BookingException("Check the search fields and transport mode.");
        LocalDateTime now = LocalDateTime.now(clock);
        String origin = from.trim();
        String destination = to.trim();
        List<Trip> available = select(trips, trip -> {
            TripSpec route = trip.details();
            return trip.getSeatsLeft() > 0
                && route.departure.isAfter(now)
                && (mode.equals("All") || trip.transportType().equals(mode))
                && contains(route.origin, origin)
                && contains(route.destination, destination);
        });
        return sorted(available);
    }

    private static boolean contains(String city, String part) {
        // Match "iz" in "İzmir" without relying on the desktop's default locale.
        int lastStart = city.length() - part.length();
        for (int start = 0; start <= lastStart; start++) {
            if (city.regionMatches(true, start, part, 0, part.length())) {
                return true;
            }
        }
        return false;
    }

    /** @return reservations in insertion order */
    public Booking[] displayBookings() { return bookings.toArray(new Booking[0]); }

    /** @param id reservation number
     * @return matching reservation
     * @throws BookingException if missing
     */
    public Booking bookingDetails(int id) {
        for (Booking b : bookings) if (b.id == id) return b;
        throw new BookingException("Unknown reservation #" + id + ".");
    }

    /** @return sum of original paid prices in TRY */
    public BigDecimal calculateRevenue() {
        BigDecimal total = BigDecimal.ZERO.setScale(2);
        for (Booking booking : bookings) {
            // A fare edit changes the next ticket, never a receipt already issued.
            total = total.add(booking.paidFare);
        }
        return total;
    }

    /** @param path UTF-8 data file to replace
     * @throws BookingException on write failure
     */
    public void save(Path path) {
        Snapshot state = new Snapshot();
        state.trips.addAll(trips);
        state.bookings.addAll(bookings);
        state.nextTripId = nextTripId;
        state.nextBookingId = nextBookingId;
        store.save(state, path);
        dirty = false;
        notifyListeners("Saved", 0);
    }

    /** @param path file previously written by save
     * @throws BookingException for invalid data, preserving existing state
     */
    public void load(Path path) {
        Snapshot loaded = store.load(path);
        trips = loaded.trips;
        bookings = loaded.bookings;
        nextTripId = loaded.nextTripId;
        nextBookingId = loaded.nextBookingId;
        dirty = false;
        notifyListeners("Loaded", 0);
    }
}
