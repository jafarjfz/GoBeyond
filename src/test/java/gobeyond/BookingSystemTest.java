package gobeyond;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import static org.junit.jupiter.api.Assertions.*;

class BookingSystemTest {
    private final Clock now = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
    private final BookingSystem system = new BookingSystem(now);
    private final Customer passenger = new Customer("Çağla Öztürk");
    private final LocalDateTime departure = LocalDateTime.now(now).plusDays(1);
    @TempDir Path dir;

    private TripSpec spec(int seats, String price) {
        return new TripSpec("Ankara","İzmir","Bir",departure,90,seats,new BigDecimal(price),"Standard");
    }

    @ParameterizedTest
    @CsvSource({"Train,95.00","Bus,100.00","Flight,112.00"})
    void pricesByMode(String mode, String expected) {
        int id = system.addTrip(mode, spec(1,"100"));
        assertEquals(new BigDecimal(expected), system.trip(id).calculatePrice());
    }

    @Test void roundsHalfUp() {
        assertEquals(new BigDecimal("0.10"), new TrainTrip(1, spec(1,"0.10")).calculatePrice());
    }

    @Test void booksLastSeat() {
        int id = system.addTrip("Flight", spec(1,"100"));
        int number = system.bookTrip(id, passenger);
        assertSame(system.trip(id), system.bookingDetails(number).trip);
        assertSame(passenger, system.bookingDetails(number).customer);
        assertEquals(0, system.trip(id).getSeatsLeft());
        assertEquals(new BigDecimal("112.00"), system.calculateRevenue());
        assertEquals(0, system.searchTrips("","","All").length);
    }

    @Test void rejectsSoldOutTrip() {
        int id = system.addTrip("Bus",spec(1,"70"));
        system.bookTrip(id, passenger);
        assertThrows(BookingException.class, () -> system.bookTrip(id, passenger));
        assertEquals(1, system.displayBookings().length);
        assertEquals(0, system.trip(id).getSeatsLeft());
        assertEquals(new BigDecimal("70.00"), system.calculateRevenue());
    }

    @ParameterizedTest @ValueSource(ints={-1,0,99})
    void rejectsUnknownId(int id) {
        assertThrows(BookingException.class, () -> system.bookTrip(id,passenger));
        assertEquals(0, system.displayBookings().length);
        assertEquals(new BigDecimal("0.00"), system.calculateRevenue());
    }

    @Test void invalidCustomerConsumesNeitherSeatNorId() {
        int id = system.addTrip("Train",spec(1,"100"));
        assertThrows(BookingException.class, () -> system.bookTrip(id,null));
        assertEquals(1, system.trip(id).getSeatsLeft());
        assertEquals(1, system.bookTrip(id,passenger));
    }

    @ParameterizedTest @NullAndEmptySource @ValueSource(strings={"  ","123","a\tb","\n"})
    void invalidName(String name) {
        assertThrows(BookingException.class, () -> new Customer(name));
    }

    @ParameterizedTest @ValueSource(strings={"-0.01","2.011","10000000"})
    void invalidMoney(String price) {
        assertThrows(BookingException.class, () -> spec(1,price));
    }

    @Test void invalidRouteCapacityModeAndTime() {
        assertThrows(BookingException.class, () -> spec(0,"1"));
        assertThrows(BookingException.class, () -> new TripSpec("A","a","C",departure,1,1,BigDecimal.ONE,"X"));
        assertThrows(BookingException.class, () -> system.addTrip("Ship",spec(1,"1")));
        assertThrows(BookingException.class, () -> system.addTrip("Bus",
            new TripSpec("A","B","C", LocalDateTime.now(now),1,1,BigDecimal.ONE,"X")));
        assertEquals(0,system.displayTrips().length);
    }

    @Test void ordersMatchesAndProtectsCatalog() {
        int first = system.addTrip("Bus",spec(3,"100"));
        int second = system.addTrip("Train",spec(3,"100"));
        int third = system.addTrip("Bus",spec(3,"100"));
        Trip[] all = system.searchTrips("ANK","iz","All");
        assertArrayEquals(new Trip[]{system.trip(second),system.trip(first),system.trip(third)},all);
        all[0] = null;
        assertEquals(second, system.displayTrips()[0].id);
        assertEquals(2,system.searchTrips("","","Bus").length);
        assertEquals(0,system.searchTrips("Adana","","All").length);
    }

    @Test void identityBasedOnId() {
        Trip a = new Flight(7,spec(2,"20"));
        Trip b = new Flight(7,spec(5,"30"));
        assertEquals(a,b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, new Flight(8,a.details()));
        assertTrue(a.toString().contains("Ankara"));
    }

    @Test void preservesRevenueAndReferencesOnEdit() {
        int id = system.addTrip("Bus",spec(2,"100"));
        system.bookTrip(id,passenger);
        system.updateTrip(id,spec(2,"200"));
        system.bookTrip(id,new Customer("Ali"));
        assertEquals(new BigDecimal("300.00"),system.calculateRevenue());
        assertThrows(BookingException.class, () -> system.deleteTrip(id));
        assertThrows(BookingException.class, () -> system.updateTrip(id,spec(1,"5")));
        assertThrows(BookingException.class, () -> system.updateTrip(id,
            new TripSpec("Ankara","Bursa","Bir",departure,90,2,BigDecimal.TEN,"Standard")));
        assertEquals(0,system.trip(id).getSeatsLeft());
    }

    @Test void listenersSeeCommittedChangesOnce() {
        List<String> actions = new ArrayList<>();
        BookingListener listener = (action,id) -> actions.add(action);
        system.addListener(listener);
        system.addListener(listener);
        int id = system.addTrip("Bus",spec(1,"2"));
        system.updateTrip(id,spec(1,"3"));
        system.deleteTrip(id);
        assertThrows(BookingException.class, () -> system.deleteTrip(id));
        system.removeListener(listener);
        system.addTrip("Bus",spec(1,"1"));
        assertEquals(Arrays.asList("Added trip","Updated trip","Deleted trip"),actions);
    }

    @Test void roundTripKeepsHistoryReferencesAndCounters() {
        int id = system.addTrip("Train",spec(3,"100"));
        system.bookTrip(id,passenger);
        system.updateTrip(id,spec(3,"200"));
        system.bookTrip(id,new Customer("Ali"));
        system.deleteTrip(system.addTrip("Bus", spec(1,"3")));
        Path file = dir.resolve("desk.tsv");
        system.save(file);
        assertFalse(system.isDirty());
        BookingSystem copy = new BookingSystem(now);
        copy.load(file);
        assertSame(copy.trip(id),copy.bookingDetails(1).trip);
        assertSame(copy.trip(id),copy.bookingDetails(2).trip);
        assertEquals(passenger.name, copy.bookingDetails(1).customer.name);
        assertEquals(1,copy.trip(id).getSeatsLeft());
        assertEquals(new BigDecimal("285.00"), copy.calculateRevenue());
        assertEquals(3,copy.bookTrip(id,passenger));
        assertEquals(3,copy.addTrip("Bus", spec(1,"3")));
        assertTrue(copy.isDirty());
    }

    @Test void pastTripsRemainReadableButUnavailable() {
        int id = system.addTrip("Bus",spec(2,"10"));
        Path file = dir.resolve("past.tsv");
        system.save(file);
        BookingSystem later = new BookingSystem(Clock.offset(now, Duration.ofDays(2)));
        later.load(file);
        assertEquals(1,later.displayTrips().length);
        assertEquals(0,later.searchTrips("","","All").length);
        assertThrows(BookingException.class, () -> later.bookTrip(id,passenger));
    }

    @ParameterizedTest @ValueSource(strings={"truncated","duplicate","orphan","full","garbage"})
    void badFileDoesNotReplaceState(String kind) throws Exception {
        Path file = dir.resolve("bad.tsv");
        system.bookTrip(system.addTrip("Bus",spec(1,"9")),passenger);
        system.save(file);
        List<String> lines = Files.readAllLines(file,StandardCharsets.UTF_8);
        switch (kind) {
            case "truncated": lines.remove(3); break;
            case "duplicate": lines.add(2,lines.get(1)); lines.set(4,"END\t2\t1"); break;
            case "orphan": lines.set(2,"B\t1\t99\tAli\t9.00"); break;
            case "full":
                lines.set(0,"GoBeyond/1\t2\t3");
                lines.add(3,"B\t2\t1\tAli\t9.00");
                lines.set(4,"END\t1\t2");
                break;
            default: lines.clear();
        }
        Files.write(file,lines,StandardCharsets.UTF_8);
        system.addTrip("Train",spec(4,"6"));
        assertThrows(BookingException.class, () -> system.load(file));
        assertTrue(system.isDirty());
        assertEquals(2,system.displayTrips().length);
        assertEquals(new BigDecimal("9.00"),system.calculateRevenue());
    }

    @Test void failedSaveDoesNotClearDirtyFlag() {
        system.addTrip("Bus", spec(1,"3"));
        assertThrows(BookingException.class, () -> system.save(dir.resolve("missing/desk.tsv")));
        assertTrue(system.isDirty());
    }

    @Test
    void searchIgnoresOuterSpacesAndMatchesDottedI() {
        int id = system.addTrip("Bus", spec(2, "50"));
        Trip[] matches = system.searchTrips("  kara ", " izM ", "All");
        assertArrayEquals(new Trip[]{system.trip(id)}, matches);
    }

    @Test
    void listenersSeeTheCurrentSaveState() {
        Path file = dir.resolve("trips.tsv");
        List<Boolean> pending = new ArrayList<>();
        system.addListener((action, id) -> pending.add(system.isDirty()));

        int trip = system.addTrip("Bus", spec(2, "50"));
        system.save(file);
        system.bookTrip(trip, passenger);
        system.load(file);

        assertEquals(Arrays.asList(true, false, true, false), pending);
        assertEquals(2, system.trip(trip).getSeatsLeft());
    }
}
