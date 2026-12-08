package examples.uniqueid;

import com.fasterxml.uuid.Generators;
import com.fasterxml.uuid.impl.TimeBasedEpochRandomGenerator;
import com.github.f4b6a3.tsid.Tsid;
import com.github.f4b6a3.tsid.TsidFactory;
import com.github.f4b6a3.ulid.Ulid;
import com.github.f4b6a3.ulid.UlidCreator;
import java.util.UUID;

public final class LibraryIds {
    private static final TimeBasedEpochRandomGenerator UUID7 = Generators.timeBasedEpochRandomGenerator();
    // Node 7 is reserved for this local example.
    private static final TsidFactory TSIDS = TsidFactory.builder().withNodeBits(10).withNode(7).build();

    public static UUID uuid7() {
        return UUID7.generate();
    }

    public static Ulid ulid() {
        return UlidCreator.getUlid();
    }

    public static Ulid monotonicUlid() {
        return UlidCreator.getMonotonicUlid();
    }

    public static Tsid tsid() {
        return TSIDS.create();
    }

    public static void main(String[] args) {
        System.out.println("JUG UUIDv7 " + uuid7());
        System.out.println("ULID " + ulid());
        System.out.println("Monotonic ULID " + monotonicUlid());
        Tsid value = tsid();
        System.out.printf("TSID %s unsigned=%s%n", value, Long.toUnsignedString(value.toLong()));
    }
}
