package dev.claudeclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

import java.util.Locale;

/** Modules only run on these servers (and in singleplayer). Only add servers that allow clients. */
public final class ServerWhitelist {
    private static final String[] HOSTS = {
            "anticheat-test.com",
            "test.ccbluex.net",
    };

    private ServerWhitelist() {}

    public static boolean isAllowed() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) return false;
        return mc.isSingleplayer() || matches(currentAddress());
    }

    /** Address the player typed, or null when it is unknown. */
    public static String currentAddress() {
        ServerData server = Minecraft.getMinecraft().getCurrentServerData();
        return server == null ? null : server.serverIP;
    }

    /** Matches a listed host or any of its subdomains, with or without a port. */
    static boolean matches(String address) {
        if (address == null) return false;
        String host = address.trim().toLowerCase(Locale.ROOT).replaceFirst(":\\d*$", "").replaceFirst("\\.$", "");
        for (String allowed : HOSTS) {
            if (host.equals(allowed) || host.endsWith("." + allowed)) return true;
        }
        return false;
    }
}
