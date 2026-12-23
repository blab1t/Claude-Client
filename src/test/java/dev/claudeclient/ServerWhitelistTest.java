package dev.claudeclient;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ServerWhitelistTest {
    @Test
    public void matchesOnlyListedHosts() {
        for (String ok : new String[]{"anticheat-test.com", " Anticheat-Test.COM ", "anticheat-test.com:25565", "anticheat-test.com.", "eu.anticheat-test.com",
                "test.ccbluex.net", "as.test.ccbluex.net"}) {
            assertTrue(ok, ServerWhitelist.matches(ok));
        }
        for (String bad : new String[]{null, "", "hypixel.net", "myanticheat-test.com", "anticheat-test.com.evil.net", "anticheat-test.org",
                "ccbluex.net", "test-offline.ccbluex.net"}) {
            assertFalse(String.valueOf(bad), ServerWhitelist.matches(bad));
        }
    }
}
