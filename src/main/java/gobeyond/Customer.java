package gobeyond;

/** Passenger named on a single-seat reservation. */
public final class Customer {
    /** Display name, including any non-ASCII characters. */
    public final String name;

    /** @param name passenger name
     * @throws BookingException for empty or invalid text
     */
    public Customer(String name) {
        this.name = TripSpec.text(name, "Passenger name");
        if (this.name.codePoints().noneMatch(Character::isLetter))
            throw new BookingException("Include a letter in the passenger name.");
    }
    @Override public String toString() { return name; }
}
