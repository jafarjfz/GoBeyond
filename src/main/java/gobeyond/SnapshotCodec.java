package gobeyond;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/** Validates an isolated copy before publishing any loaded records. */
final class SnapshotCodec implements TextStore.Codec<Snapshot> {
    @Override public List<String> encode(Snapshot state) {
        List<String> rows = new ArrayList<>();
        rows.add("GoBeyond/1\t" + state.nextTripId + "\t" + state.nextBookingId);
        for (Trip t : state.trips) {
            TripSpec s = t.details();
            rows.add(String.join("\t", "T", String.valueOf(t.id), t.transportType(), s.origin,
                s.destination, s.company, s.departure.format(TripSpec.FORMAT),
                String.valueOf(s.minutes), String.valueOf(s.capacity), s.baseFare.toPlainString(), s.option));
        }
        for (Booking b : state.bookings)
            rows.add(String.join("\t", "B", String.valueOf(b.id), String.valueOf(b.trip.id),
                b.customer.name, b.paidFare.toPlainString()));
        rows.add("END\t" + state.trips.size() + "\t" + state.bookings.size());
        return rows;
    }

    @Override public Snapshot decode(List<String> lines) {
        Snapshot result = new Snapshot();
        Map<Integer, Trip> byId = new HashMap<>();
        Set<Integer> bookingIds = new HashSet<>();
        int row = 0;
        try {
            String[] header = lines.get(0).split("\t", -1);
            require(header.length == 3 && header[0].equals("GoBeyond/1"));
            result.nextTripId = positive(header[1]);
            result.nextBookingId = positive(header[2]);
            for (row = 1; row < lines.size() - 1; row++) {
                String[] f = lines.get(row).split("\t", -1);
                int id = positive(f[1]);
                if (f[0].equals("T")) {
                    require(f.length == 11 && id < result.nextTripId && !byId.containsKey(id));
                    TripSpec spec = new TripSpec(f[3], f[4], f[5],
                        LocalDateTime.parse(f[6], TripSpec.FORMAT), positive(f[7]),
                        positive(f[8]), money(f[9]), f[10]);
                    Trip trip = BookingSystem.create(id, f[2], spec);
                    byId.put(id, trip);
                    result.trips.add(trip);
                } else {
                    require(f[0].equals("B") && f.length == 5 && id < result.nextBookingId && bookingIds.add(id));
                    Trip trip = byId.get(positive(f[2]));
                    Booking b = new Booking(id, trip, new Customer(f[3]), money(f[4]));
                    trip.reserveSeat();
                    result.bookings.add(b);
                }
            }
            require(lines.get(row).equals("END\t" + result.trips.size() + "\t" + result.bookings.size()));
            return result;
        } catch (RuntimeException e) {
            throw new BookingException("Invalid booking file near line " + (row + 1) + ". Nothing loaded.", e);
        }
    }

    private static BigDecimal money(String text) {
        require(text.matches("[0-9]{1,8}\\.[0-9]{2}"));
        return new BigDecimal(text);
    }
    private static int positive(String text) {
        int n = Integer.parseInt(text);
        require(n > 0);
        return n;
    }
    private static void require(boolean valid) {
        if (!valid) throw new IllegalArgumentException("Invalid row or reference");
    }
}
