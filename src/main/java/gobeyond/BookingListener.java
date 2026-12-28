package gobeyond;

/** Receives committed changes on the calling thread. */
@FunctionalInterface
public interface BookingListener {
    /** Refresh views after a successful change.
     * @param action operation performed
     * @param id affected trip or reservation number, zero for a file operation
     */
    void onChange(String action, int id);
}
