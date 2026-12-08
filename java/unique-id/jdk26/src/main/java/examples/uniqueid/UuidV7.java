package examples.uniqueid;

import java.util.UUID;

public final class UuidV7 {
    public static long epochMillis(UUID id) {
        if (id.version() != 7 || id.variant() != 2) {
            throw new IllegalArgumentException("Expected an RFC 9562 UUIDv7");
        }
        return id.getMostSignificantBits() >>> 16;
    }

    public static void main(String[] args) {
        long now = System.currentTimeMillis();
        for (long time : new long[]{now, now, now - 1}) {
            UUID id = UUID.ofEpochMillis(time);
            System.out.printf("%s epochMillis=%d%n", id, epochMillis(id));
        }
    }
}
