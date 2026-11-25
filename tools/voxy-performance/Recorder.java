package perf;

import java.io.*;
import java.nio.file.*;
import java.util.Arrays;

/** No disk I/O on the rendering thread. FG is disabled for every timed run. */
public class Recorder {
    private static long[] times = new long[262144];
    private static int[] results = new int[times.length];
    private static int count;

    public static void start() {
        Runtime.getRuntime().addShutdownHook(new Thread(Recorder::write));
    }
    public static synchronized void present(int result) {
        long now = System.nanoTime();
        if (count == times.length) {
            times = Arrays.copyOf(times, count * 2);
            results = Arrays.copyOf(results, count * 2);
        }
        times[count] = now;
        results[count++] = result;
    }
    private static synchronized void write() {
        try (var out = Files.newBufferedWriter(Path.of("present.csv"))) {
            out.write("nanoTime,vkResult\n");
            for (int i = 0; i < count; i++) out.write(times[i] + "," + results[i] + "\n");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
