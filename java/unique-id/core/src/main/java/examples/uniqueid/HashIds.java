package examples.uniqueid;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;

import static java.nio.charset.StandardCharsets.UTF_8;

public final class HashIds {
    public static String digest(String algorithm, String input) throws NoSuchAlgorithmException {
        return HexFormat.of().formatHex(MessageDigest.getInstance(algorithm).digest(input.getBytes(UTF_8)));
    }

    public record Collision(String first, String second, String prefix) {}

    public static Collision truncatedCollision() throws NoSuchAlgorithmException {
        var seen = new HashMap<String, String>();
        for (int counter = 0; counter <= 256; counter++) {
            String input = CompositeIds.fullCounter(1000, 15, 1, counter);
            String prefix = digest("SHA-256", input).substring(0, 2);
            String earlier = seen.putIfAbsent(prefix, input);
            if (earlier != null) {
                return new Collision(earlier, input, prefix);
            }
        }
        throw new AssertionError("257 inputs must share an 8-bit prefix");
    }

    public static void main(String[] args) throws NoSuchAlgorithmException {
        String input = CompositeIds.fullRandom(1000, 15, 1, 42);
        System.out.printf("%s hashCode=%d MD5=%s SHA-256=%s%n", input, input.hashCode(),
                digest("MD5", input), digest("SHA-256", input));
        System.out.printf("Aa=%d BB=%d%n", "Aa".hashCode(), "BB".hashCode());
        System.out.println(truncatedCollision());
    }
}
