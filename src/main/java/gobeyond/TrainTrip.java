package gobeyond;

import java.math.BigDecimal;

/** Train pricing policy with 5% rail discount. */
public final class TrainTrip extends Trip {
    /** @param id catalog number
     * @param spec validated departure data
     */
    public TrainTrip(int id, TripSpec spec) { super(id, spec); }

    @Override public BigDecimal calculatePrice() { return adjusted("0.95"); }
    @Override public String transportType() { return "Train"; }
}
