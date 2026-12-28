package gobeyond;

import java.math.BigDecimal;

/** Flight pricing policy with 12% airport charge. */
public final class Flight extends Trip {
    /** @param id catalog number
     * @param spec validated departure data
     */
    public Flight(int id, TripSpec spec) { super(id, spec); }

    @Override public BigDecimal calculatePrice() { return adjusted("1.12"); }
    @Override public String transportType() { return "Flight"; }
}
