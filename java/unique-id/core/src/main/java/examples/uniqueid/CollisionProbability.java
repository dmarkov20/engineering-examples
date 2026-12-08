package examples.uniqueid;

import java.util.Locale;
import java.util.Random;

public final class CollisionProbability {
    public static double expectedPairs(long count, int bits) {
        if (count < 0 || bits < 1 || bits > 128) {
            throw new IllegalArgumentException("Expected count >= 0 and 1..128 random bits");
        }
        if (count < 2) {
            return 0;
        }
        return Math.scalb((double) count * (count - 1), -bits - 1);
    }

    public static double atLeastOne(long count, int bits) {
        double pairs = expectedPairs(count, bits);
        if (bits < 63 && count > (1L << bits)) {
            return 1; // Pigeonhole principle.
        }
        if (count == 2) {
            return Math.scalb(1.0, -bits); // Only one possible pair.
        }
        return -Math.expm1(-pairs);
    }

    public record Sample(int draws, int distinct, long pairs) {
        public int repeats() {
            return draws - distinct;
        }
    }

    public static Sample experiment(int count, int bits, long seed) {
        if (count < 0 || bits < 1 || bits > 20) {
            throw new IllegalArgumentException("Small-space experiment requires count >= 0 and 1..20 bits");
        }
        var random = new Random(seed);
        int[] frequencies = new int[1 << bits];
        int distinct = 0;
        long pairs = 0;
        for (int i = 0; i < count; i++) {
            int value = random.nextInt(frequencies.length);
            int previous = frequencies[value]++;
            pairs += previous;
            if (previous == 0) {
                distinct++;
            }
        }
        return new Sample(count, distinct, pairs);
    }

    public static void main(String[] args) {
        if (args.length == 1 && args[0].equals("curve")) {
            System.out.println("draws,16,32,64");
            for (int step = 10; step <= 110; step++) {
                long n = Math.round(Math.pow(10, step / 10.0));
                System.out.printf(Locale.ROOT, "%d,%.12g,%.12g,%.12g%n", n,
                        atLeastOne(n, 16), atLeastOne(n, 32), atLeastOne(n, 64));
            }
            return;
        }
        System.out.println("bits,1000,10000,100000,1000000,1000000000");
        for (int bits : new int[]{16, 32, 64, 74, 80, 122, 128}) {
            System.out.print(bits);
            for (long count : new long[]{1000, 10000, 100000, 1000000, 1000000000}) {
                System.out.printf(Locale.ROOT, ",%.6g", atLeastOne(count, bits));
            }
            System.out.println();
        }
        var sample = experiment(1000, 16, 42);
        System.out.printf(Locale.ROOT, "16 bits, seed 42: %s, repeats=%d, expected pairs=%.4f%n",
                sample, sample.repeats(), expectedPairs(sample.draws(), 16));
    }
}
