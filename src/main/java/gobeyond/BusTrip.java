package gobeyond;

import java.math.BigDecimal;

/** Bus pricing policy with base fare. */
public final class BusTrip extends Trip {
    /** @param id catalog number
     * @param spec validated departure data
     */
    public BusTrip(int id, TripSpec spec) { super(id, spec); }

    @Override public BigDecimal calculatePrice() { return adjusted("1.00"); }
    @Override public String transportType() { return "Bus"; }
}
