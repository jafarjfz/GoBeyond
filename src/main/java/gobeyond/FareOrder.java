package gobeyond;

import java.util.Comparator;

/** Lowest payable fare first, then departure ID for ties. */
public final class FareOrder implements Comparator<Trip> {
    @Override public int compare(Trip a, Trip b) {
        int price = a.calculatePrice().compareTo(b.calculatePrice());
        return price != 0 ? price : Integer.compare(a.id, b.id);
    }
}
