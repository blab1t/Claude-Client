package dev.claudeclient.update;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.util.Base64;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class UpdaterTest {
    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    private static KeyPair keys() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
        generator.initialize(256);
        return generator.generateKeyPair();
    }

    private static String signed(String text, KeyPair keys) throws Exception {
        Signature signature = Signature.getInstance("SHA256withECDSA");
        signature.initSign(keys.getPrivate());
        signature.update(text.getBytes("UTF-8"));
        return text + " " + Base64.getEncoder().encodeToString(signature.sign()) + "\n";
    }

    private static void assertRefused(String line, KeyPair keys) {
        try {
            Updater.read(line, "public", keys.getPublic());
        } catch (GeneralSecurityException | IllegalArgumentException expected) {
            return;
        }
        fail("Accepted " + line);
    }

    @Test
    public void onlyTakesWhatTheOwnerSigned() throws Exception {
        KeyPair keys = keys();
        String line = signed("public 0.3.0 abc", keys);
        assertEquals("0.3.0", Updater.read(line, "public", keys.getPublic())[1]);

        assertRefused(line.replace("0.3.0", "9.9.9"), keys);
        assertRefused(line.replace("abc", "abd"), keys);
        assertRefused(signed("public 0.3.0 abc", keys()), keys);
        assertRefused(signed("premium 0.3.0 abc", keys), keys);
        assertRefused(signed("public ../0.3.0 abc", keys), keys);
        assertRefused("public 0.3.0 abc", keys);
        assertRefused("<html>Not found</html>", keys);
        assertRefused("", keys);
    }

    @Test
    public void comparesVersionsByNumber() {
        assertTrue(Updater.isNewer("0.2.0", "0.1.0"));
        assertTrue(Updater.isNewer("0.10.0", "0.9.9"));
        assertTrue(Updater.isNewer("1.0", "0.9.9"));
        assertTrue(Updater.isNewer("0.2.0.1", "0.2.0"));
        assertFalse(Updater.isNewer("0.2.0", "0.2.0"));
        assertFalse(Updater.isNewer("0.2", "0.2.0"));
        assertFalse(Updater.isNewer("0.1.9", "0.2.0"));
    }

    @Test
    public void swapsTheJarOnceTheGameLetsGoOfIt() throws Exception {
        Path mods = folder.newFolder("mods").toPath(), waiting = folder.newFolder("update").toPath();
        Path old = mods.resolve("client-0.1.0.jar"), fresh = waiting.resolve("0.2.0.jar"), target = mods.resolve("client-0.2.0.jar");
        Files.write(old, new byte[]{1});
        Files.write(fresh, new byte[]{2});
        // Like the running game, this keeps Windows from deleting the file.
        InputStream lock = new FileInputStream(old.toFile());
        new Thread(() -> {
            try {
                Thread.sleep(500);
                lock.close();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }).start();
        Swap.main(new String[]{old.toString(), fresh.toString(), target.toString()});
        assertArrayEquals(new String[]{"client-0.2.0.jar"}, mods.toFile().list());
        assertArrayEquals(new byte[]{2}, Files.readAllBytes(target));
        assertEquals(0, waiting.toFile().list().length);
    }

    @Test
    public void keepsAFileNameWithoutAVersion() throws Exception {
        Path mods = folder.newFolder("mods").toPath(), jar = mods.resolve("client.jar"), fresh = folder.getRoot().toPath().resolve("0.2.0.jar");
        Files.write(jar, new byte[]{1});
        Files.write(fresh, new byte[]{2});
        Swap.main(new String[]{jar.toString(), fresh.toString(), jar.toString()});
        assertArrayEquals(new String[]{"client.jar"}, mods.toFile().list());
        assertArrayEquals(new byte[]{2}, Files.readAllBytes(jar));
    }
}
