package dev.claudeclient.update;

import dev.claudeclient.gui.Toast;
import dev.claudeclient.module.ModuleManager;
import dev.claudeclient.setting.BooleanSetting;
import net.minecraftforge.fml.common.ModContainer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigInteger;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/**
 * Looks for a newer version when the game starts and downloads it in the background. When the game closes,
 * {@link Swap} puts it into the place of the old one.
 *
 * <p>An update is code that runs on the player's computer, so the website is not trusted: only what is signed with
 * the private key that belongs to {@link #KEY} gets installed.
 */
public final class Updater {
    /** One folder per edition, with latest.txt and the jars. */
    private static final String SITE = "https://client.blabit.dev/";
    private static final String KEY = "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEM9caXB/CQax19aZN/bkqJZGJcbOjOcll4TuxrjO8w/6MBE+NlmI6/bU4bdxRnpQVbdwRF0+OEb4VV4uixszPWA==";
    private static final int LARGEST_JAR = 20_000_000;
    private static final Logger LOG = LogManager.getLogger("ClaudeClient");

    public static final BooleanSetting enabled = new BooleanSetting("Auto update", true);

    private static volatile String status = "";

    static {
        enabled.setDescription("Looks for a new version when the game starts and installs it when you close the game.");
    }

    private Updater() {}

    /** For the player: which version this is, and what is going on. */
    public static String status() {
        return status;
    }

    /** @param folder where a new version waits until the game closes */
    public static void start(ModContainer mod, Path folder) {
        String version = mod.getVersion();
        File jar = mod.getSource();
        status = "Version " + version + ".";
        // Not a jar when started from the source code.
        if (!enabled.get() || !jar.isFile()) return;
        Thread thread = new Thread(() -> {
            try {
                update(version, jar.toPath(), folder);
            } catch (Exception e) {
                LOG.warn("Could not look for updates: {}", e.toString());
                status = "Version " + version + ". Could not look for updates.";
            }
        }, "ClaudeClient updater");
        thread.setDaemon(true);
        thread.start();
    }

    private static void update(String version, Path jar, Path folder) throws Exception {
        String edition = ModuleManager.isPremium() ? "premium" : "public", address = address(edition);
        if (address == null) return;
        PublicKey key = KeyFactory.getInstance("EC").generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(KEY)));
        String[] latest = read(new String(get(address + "latest.txt", 2000, version), StandardCharsets.UTF_8), edition, key);
        String newest = latest[1], hash = latest[2];
        if (!isNewer(newest, version)) {
            status = "Version " + version + ", the latest one.";
            return;
        }
        Path fresh = folder.resolve(newest + ".jar");
        if (!Files.exists(fresh) || !hash.equals(sha256(Files.readAllBytes(fresh)))) {
            byte[] content = get(address + newest + ".jar", LARGEST_JAR, version);
            if (!hash.equals(sha256(content))) throw new IOException("Damaged download of " + newest);
            Files.createDirectories(folder);
            Files.write(fresh, content);
        }
        // The swapping program must not run from either jar, or it would lock that one itself.
        Path program = folder.resolve(Swap.class.getName().replace('.', '/') + ".class");
        Files.createDirectories(program.getParent());
        try (InputStream in = Swap.class.getResourceAsStream("Swap.class")) {
            Files.copy(in, program, StandardCopyOption.REPLACE_EXISTING);
        }
        Path target = jar.resolveSibling(jar.getFileName().toString().replace(version, newest));
        Runtime.getRuntime().addShutdownHook(new Thread(() -> swap(folder, jar, fresh, target), "ClaudeClient update"));
        LOG.info("Version {} is ready", newest);
        status = "Version " + version + ". " + newest + " is ready and gets installed when you close the game.";
        Toast.show("Update " + newest + " gets installed when you close the game");
    }

    private static void swap(Path folder, Path jar, Path fresh, Path target) {
        if (!enabled.get()) return;
        File bin = new File(System.getProperty("java.home"), "bin"), windowless = new File(bin, "javaw.exe");
        String java = (windowless.exists() ? windowless : new File(bin, "java")).getPath();
        try {
            new ProcessBuilder(java, "-cp", folder.toString(), Swap.class.getName(), jar.toString(), fresh.toString(), target.toString())
                    .redirectErrorStream(true).redirectOutput(folder.resolve("log.txt").toFile()).start();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /** Where an edition gets its updates. A premium build has a folder of its own, or no updates when it names none. */
    private static String address(String edition) throws IOException {
        if (edition.equals("public")) return SITE + "public/";
        try (InputStream in = Updater.class.getResourceAsStream("/premium-updates")) {
            return in == null ? null : SITE + new String(readAll(in, 200), StandardCharsets.UTF_8).trim() + "/";
        }
    }

    /**
     * Checks latest.txt, which is one line: edition, version, SHA-256 of the jar, and the signature of all that.
     *
     * @return these four words
     */
    static String[] read(String line, String edition, PublicKey key) throws GeneralSecurityException {
        String[] words = line.trim().split(" ");
        if (words.length != 4) throw new GeneralSecurityException("Not an update: " + line);
        Signature signature = Signature.getInstance("SHA256withECDSA");
        signature.initVerify(key);
        signature.update((words[0] + " " + words[1] + " " + words[2]).getBytes(StandardCharsets.UTF_8));
        if (!signature.verify(Base64.getDecoder().decode(words[3]))) throw new GeneralSecurityException("Wrong signature");
        if (!words[0].equals(edition)) throw new GeneralSecurityException("An update for " + words[0]);
        if (!words[1].matches("\\d+(\\.\\d+)*")) throw new GeneralSecurityException("Not a version: " + words[1]);
        return words;
    }

    /** Compares versions such as 0.9.0 and 0.10.0 number by number. */
    static boolean isNewer(String version, String than) {
        String[] a = version.split("\\."), b = than.split("\\.");
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int left = i < a.length ? Integer.parseInt(a[i]) : 0, right = i < b.length ? Integer.parseInt(b[i]) : 0;
            if (left != right) return left > right;
        }
        return false;
    }

    private static String sha256(byte[] content) throws GeneralSecurityException {
        return String.format("%064x", new BigInteger(1, MessageDigest.getInstance("SHA-256").digest(content)));
    }

    private static byte[] get(String address, int limit, String version) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setConnectTimeout(10_000);
        connection.setReadTimeout(20_000);
        connection.setRequestProperty("User-Agent", "ClaudeClient/" + version);
        // Java's own message contains the address. Players share their logs, and the one for premium is secret.
        if (connection.getResponseCode() != 200) throw new IOException("The website answered " + connection.getResponseCode());
        try (InputStream in = connection.getInputStream()) {
            return readAll(in, limit);
        } finally {
            connection.disconnect();
        }
    }

    private static byte[] readAll(InputStream in, int limit) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        for (int count; (count = in.read(buffer)) >= 0; ) {
            out.write(buffer, 0, count);
            if (out.size() > limit) throw new IOException("Larger than " + limit + " bytes");
        }
        return out.toByteArray();
    }
}
