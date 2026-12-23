package dev.claudeclient.update;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/**
 * Replaces the old jar with the new one. Runs as a program of its own once the game closes, because Windows keeps the
 * jar locked until then. {@link Updater} starts it from a copy of this one class, so it must not use any other.
 */
public final class Swap {
    private Swap() {}

    /** The old jar, the new one, and where the new one belongs. */
    public static void main(String[] args) throws Exception {
        Path old = Paths.get(args[0]), fresh = Paths.get(args[1]), target = Paths.get(args[2]);
        // First next to the old one, under a name that Forge ignores. From there it only has to be renamed.
        Path ready = target.resolveSibling(target.getFileName() + ".new");
        Files.copy(fresh, ready, StandardCopyOption.REPLACE_EXISTING);
        for (int i = 0; i < 600; i++) {
            try {
                // Never two at once: Forge does not start then.
                Files.deleteIfExists(old);
                Files.move(ready, target, StandardCopyOption.REPLACE_EXISTING);
                Files.deleteIfExists(fresh);
                System.out.println("Installed " + target);
                return;
            } catch (IOException e) {
                Thread.sleep(200);
            }
        }
        if (Files.exists(old)) Files.deleteIfExists(ready);
        System.out.println("Gave up, something still uses " + old);
    }
}
