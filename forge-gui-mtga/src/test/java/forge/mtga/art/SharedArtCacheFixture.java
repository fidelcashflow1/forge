package forge.mtga.art;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;

/** Two local Arena servers can finish downloading the same crop at once. */
public final class SharedArtCacheFixture {
    public static void main(String[] args) throws Exception {
        var dir = Files.createTempDirectory("shared-crop");
        var dest = dir.resolve("test.jpg");
        var pool = Executors.newFixedThreadPool(2);
        try {
            byte[] a = new byte[32768], b = new byte[65536];
            Arrays.fill(b, (byte) 1);
            var start = new CyclicBarrier(2);
            for (int i = 0; i < 20; i++) {
                var first = pool.submit(() -> {
                    start.await();
                    ArtFetcher.saveCrop(new ByteArrayInputStream(a), dest.toFile());
                    return null;
                });
                var second = pool.submit(() -> {
                    start.await();
                    ArtFetcher.saveCrop(new ByteArrayInputStream(b), dest.toFile());
                    return null;
                });
                first.get();
                second.get();
                byte[] saved = Files.readAllBytes(dest);
                if (!Arrays.equals(saved, a) && !Arrays.equals(saved, b)) throw new AssertionError("partial crop");
                Files.delete(dest);
            }
        } finally {
            pool.shutdownNow();
            Files.deleteIfExists(dest);
            Files.delete(dir); // also checks that no staging files were left behind
        }
        System.out.println("SHARED ART CACHE OK");
    }
}
