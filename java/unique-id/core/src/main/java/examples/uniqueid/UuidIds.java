package examples.uniqueid;

import java.nio.ByteBuffer;
import java.util.HexFormat;
import java.util.UUID;

import static java.nio.charset.StandardCharsets.UTF_8;

public final class UuidIds {
    public static byte[] binary(UUID id) {
        return ByteBuffer.allocate(16).putLong(id.getMostSignificantBits())
                .putLong(id.getLeastSignificantBits()).array();
    }

    public static UUID fromBinary(byte[] data) {
        if (data.length != 16) {
            throw new IllegalArgumentException("Expected 16 UUID bytes");
        }
        var buffer = ByteBuffer.wrap(data);
        return new UUID(buffer.getLong(), buffer.getLong());
    }

    public static UUID named(UUID namespace, String name) {
        byte[] text = name.getBytes(UTF_8);
        return UUID.nameUUIDFromBytes(ByteBuffer.allocate(16 + text.length)
                .put(binary(namespace)).put(text).array());
    }

    public static void main(String[] args) {
        UUID dns = UUID.fromString("6ba7b810-9dad-11d1-80b4-00c04fd430c8");
        for (UUID id : new UUID[]{UUID.randomUUID(), named(dns, "www.example.com")}) {
            System.out.printf("%s v%d variant=%d bytes=%s%n", id, id.version(), id.variant(),
                    HexFormat.of().formatHex(binary(id)));
        }
    }
}
