package gobeyond;

import java.util.ArrayList;

/** State owned exclusively by the booking service. */
final class Snapshot {
    final ArrayList<Trip> trips = new ArrayList<>();
    final ArrayList<Booking> bookings = new ArrayList<>();
    int nextTripId = 1;
    int nextBookingId = 1;
}
