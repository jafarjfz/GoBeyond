package gobeyond;

/** A validation or storage error with a message suitable for the operator. */
public final class BookingException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    /** @param message reason the request failed */
    public BookingException(String message) { super(message); }

    BookingException(String message, Throwable cause) { super(message, cause); }
}
