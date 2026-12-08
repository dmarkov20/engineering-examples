package examples.uniqueid;

import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Random;
import java.util.SplittableRandom;
import java.util.concurrent.ThreadLocalRandom;
import java.util.random.RandomGenerator;

public final class RandomIds {
    public record Bits128(long high, long low) {
        public String hex() {
            return HexFormat.of().toHexDigits(high) + HexFormat.of().toHexDigits(low);
        }
    }

    public static int bits32(RandomGenerator random) {
        return random.nextInt();
    }

    public static long bits64(RandomGenerator random) {
        return random.nextLong();
    }

    public static Bits128 bits128(RandomGenerator random) {
        return new Bits128(random.nextLong(), random.nextLong());
    }

    private static void sample(String label, RandomGenerator random) {
        System.out.printf("%-18s %08x %016x %s%n", label, bits32(random), bits64(random), bits128(random).hex());
    }

    public static void main(String[] args) {
        sample("Random", new Random(42));
        sample("ThreadLocalRandom", ThreadLocalRandom.current());
        sample("SplittableRandom", new SplittableRandom(42));
        sample("SecureRandom", new SecureRandom());
        sample("L64X128MixRandom", RandomGenerator.of("L64X128MixRandom"));
    }
}
