package gobeyond;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.List;

/** UTF-8 document storage with replace-on-success writes.
 * @param <T> document type
 */
final class TextStore<T> {
    interface Codec<T> {
        List<String> encode(T value);
        T decode(List<String> lines);
    }
    private final Codec<T> codec;
    TextStore(Codec<T> codec) { this.codec = codec; }

    T load(Path path) {
        try {
            return codec.decode(Files.readAllLines(path, StandardCharsets.UTF_8));
        } catch (IOException | SecurityException e) {
            throw new BookingException("Cannot read " + path + ". Check file access.", e);
        }
    }

    void save(T value, Path path) {
        try {
            Path target = path.toAbsolutePath();
            Path tmp = Files.createTempFile(target.getParent(), "gobeyond-", ".tmp");
            try {
                Files.write(tmp, codec.encode(value), StandardCharsets.UTF_8);
                try {
                    Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally { Files.deleteIfExists(tmp); }
        } catch (IOException | SecurityException e) {
            throw new BookingException("Cannot save " + path + ". Check folder permissions.", e);
        }
    }
}
