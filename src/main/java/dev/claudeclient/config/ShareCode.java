package dev.claudeclient.config;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterOutputStream;

/** A config as one line of text to send in a chat. The text comes from other people, so nothing in it is trusted. */
final class ShareCode {
    private static final String START = "ClaudeClient:";
    /** Far more than any real config has. A short code could otherwise unpack to gigabytes. */
    private static final int LONGEST = 1 << 20;

    private ShareCode() {}

    static String encode(JsonObject json) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        Deflater best = new Deflater(Deflater.BEST_COMPRESSION);
        try (DeflaterOutputStream out = new DeflaterOutputStream(bytes, best)) {
            out.write(json.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        } finally {
            best.end();
        }
        return START + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes.toByteArray());
    }

    /** Reads a code, or the content of a config file. Returns null when the text is neither. */
    static JsonObject decode(String text) {
        if (text == null || text.length() > LONGEST) return null;
        try {
            int start = text.indexOf(START);
            // Chats break long lines and people copy what stands around the code.
            String json = start < 0 ? text : unpack(text.substring(start + START.length()).trim().split("[^A-Za-z0-9_\\-\\s]", 2)[0].replaceAll("\\s", ""));
            return new JsonParser().parse(json).getAsJsonObject();
        } catch (IOException | JsonParseException | IllegalStateException | IllegalArgumentException e) {
            return null;
        }
    }

    private static String unpack(String code) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream() {
            @Override
            public synchronized void write(byte[] from, int offset, int length) {
                if (count + length > LONGEST) throw new IllegalArgumentException("Too long");
                super.write(from, offset, length);
            }
        };
        try (InflaterOutputStream out = new InflaterOutputStream(bytes)) {
            out.write(Base64.getUrlDecoder().decode(code));
        }
        return new String(bytes.toByteArray(), StandardCharsets.UTF_8);
    }
}
