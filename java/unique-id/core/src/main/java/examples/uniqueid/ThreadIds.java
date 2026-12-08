package examples.uniqueid;

import java.util.function.LongSupplier;

public final class ThreadIds {
    public static String nextId(LongSupplier clock) {
        return clock.getAsLong() + "-" + Thread.currentThread().threadId();
    }

    public static void main(String[] args) throws InterruptedException {
        Runnable demo = () -> {
            LongSupplier fixed = () -> 1000;
            System.out.printf("virtual=%s live=%s fixed=%s again=%s%n",
                    Thread.currentThread().isVirtual(), nextId(System::currentTimeMillis),
                    nextId(fixed), nextId(fixed));
        };
        var platform = Thread.ofPlatform().start(demo);
        var virtual = Thread.ofVirtual().start(demo);
        platform.join();
        virtual.join();
    }
}
