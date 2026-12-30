package dev.claudeclient;

import dev.claudeclient.config.ConfigManager;
import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.KeySetting;
import dev.claudeclient.setting.ModeSetting;
import dev.claudeclient.setting.NumberSetting;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class ConfigManagerTest {
    private static final class Fake extends Module {
        final NumberSetting range = add(new NumberSetting("Range", 3, 0, 6, 0.1));
        final ModeSetting mode = add(new ModeSetting("Mode", "A", "A", "B"));
        final BooleanSetting flag = add(new BooleanSetting("Flag", false));
        final KeySetting extraKey = add(new KeySetting("Extra key"));

        Fake(String name) {
            super(name, Category.MISC, "");
        }
    }

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();
    private final Fake module = new Fake("Fake");
    private ConfigManager configs;

    @Before
    public void setUp() {
        configs = new ConfigManager(folder.getRoot(), Collections.<Module>singleton(module));
        configs.loadLast();
    }

    private File file(String name) {
        return new File(folder.getRoot(), "configs/" + name);
    }

    @Test
    public void configsKeepTheirOwnValues() {
        assertTrue(configs.create("legit"));
        module.setEnabled(true);
        module.setKey(19);
        module.range.set(4.234);
        module.mode.set("B");
        module.flag.set(true);
        module.extraKey.set(35);
        assertTrue(configs.save());
        assertTrue(configs.switchTo("default"));
        assertEquals(0, (int) module.extraKey.get());
        assertTrue(configs.switchTo("legit"));
        assertEquals(35, (int) module.extraKey.get());
        assertTrue(configs.switchTo("default"));
        assertFalse(module.isEnabled());
        assertEquals(0, module.getKey());
        assertEquals(3, module.range.get(), 0);

        assertTrue(configs.switchTo("legit"));
        assertTrue(module.isEnabled() && module.flag.get());
        assertEquals(19, module.getKey());
        assertEquals(4.2, module.range.get(), 0);
        assertEquals("B", module.mode.get());

        ConfigManager restarted = new ConfigManager(folder.getRoot(), Collections.<Module>singleton(new Fake("Fake")));
        restarted.loadLast();
        assertEquals("legit", restarted.getCurrent());
    }

    @Test
    public void newConfigsStartFromScratch() {
        module.setEnabled(true);
        module.range.set(5.0);
        assertTrue(configs.save());
        assertTrue(configs.create("fresh"));
        assertFalse(module.isEnabled());
        assertEquals(3, module.range.get(), 0);
        assertTrue(configs.switchTo("default"));
        assertTrue(module.isEnabled());
        assertEquals(5, module.range.get(), 0);
    }

    @Test
    public void copiesAndRenames() {
        module.setEnabled(true);
        module.range.set(5.0);
        assertEquals("default-2", configs.duplicate("default"));
        assertEquals("default-3", configs.duplicate("default"));
        assertEquals("default", configs.getCurrent());
        assertEquals(1, configs.countEnabled("default-2"));

        assertFalse(configs.rename("default", "default-2"));
        assertFalse(configs.rename("default", "../evil"));
        assertTrue(configs.rename("default", "Main"));
        assertEquals("Main", configs.getCurrent());
        assertTrue(configs.rename("Main", "main"));
        assertEquals(Arrays.asList("default-2", "default-3", "main"), configs.list());

        module.range.set(1.0);
        assertTrue(configs.save());
        assertTrue(configs.switchTo("default-2"));
        assertEquals(5, module.range.get(), 0);
        assertTrue(configs.switchTo("main"));
        assertEquals(1, module.range.get(), 0);
    }

    @Test
    public void onlySavesWhenAsked() {
        assertFalse(configs.isChanged());
        module.setEnabled(true);
        assertTrue(configs.isChanged());
        assertFalse(configs.hasChangedSettings());
        module.range.set(5.0);
        assertTrue(configs.hasChangedSettings());
        assertTrue(configs.saveState());
        assertTrue(configs.switchTo("default"));
        assertEquals(3, module.range.get(), 0);
        assertFalse(module.isEnabled() || configs.isChanged());

        module.range.set(5.0);
        assertTrue(configs.create("other"));
        assertTrue(configs.switchTo("default"));
        assertEquals(3, module.range.get(), 0);
    }

    @Test
    public void savingOverAnotherConfigReplacesIt() {
        module.range.set(5.0);
        assertTrue(configs.save());
        assertTrue(configs.create("other"));
        module.flag.set(true);
        assertTrue(configs.save());

        assertTrue(configs.switchTo("default"));
        module.setKey(19);
        assertTrue(configs.saveTo("other"));
        assertEquals("other", configs.getCurrent());
        assertFalse(configs.isChanged());
        assertEquals(Arrays.asList("default", "other"), configs.list());
        assertTrue(configs.switchTo("default"));
        assertEquals(0, module.getKey());
        assertTrue(configs.switchTo("other"));
        assertEquals(5, module.range.get(), 0);
        assertFalse(module.flag.get());
        assertEquals(19, module.getKey());
        assertFalse(configs.saveTo("../evil"));
    }

    @Test
    public void exportsAndImports() throws Exception {
        module.range.set(5.0);
        module.setEnabled(true);
        // Not saved yet, but what gets sent is what the player sees.
        String code = configs.export("default");
        assertTrue(configs.switchTo("default"));
        assertEquals("default-2", configs.importFrom("try this:\n" + code.substring(0, 40) + "\n" + code.substring(40) + "\n"));
        assertEquals("default", configs.getCurrent());
        assertEquals(3, module.range.get(), 0);
        assertTrue(configs.switchTo("default-2"));
        assertEquals(5, module.range.get(), 0);
        assertTrue(module.isEnabled());
        assertEquals("imported", configs.importFrom(new String(Files.readAllBytes(file("default.json").toPath()), "UTF-8")));

        int count = configs.list().size();
        StringBuilder zeros = new StringBuilder("{\"a\":\"");
        for (int i = 0; i < 1 << 21; i++) zeros.append('0');
        java.io.ByteArrayOutputStream bomb = new java.io.ByteArrayOutputStream();
        try (java.util.zip.DeflaterOutputStream out = new java.util.zip.DeflaterOutputStream(bomb)) {
            out.write(zeros.append("\"}").toString().getBytes("UTF-8"));
        }
        String big = "ClaudeClient:" + java.util.Base64.getUrlEncoder().encodeToString(bomb.toByteArray());
        for (String bad : new String[]{null, "", "hello", "{}", "[]", "{\"Fake\":1}", "{\"modules\":3}", "ClaudeClient:", "ClaudeClient:abc", code.substring(0, code.length() / 2), big}) {
            assertNull(configs.importFrom(bad));
        }
        assertEquals(count, configs.list().size());
        assertEquals("imported-2", configs.importFrom("{\"name\":\"../evil\",\"modules\":{\"Fake\":{\"settings\":{\"Range\":99}}}}"));
        assertTrue(configs.switchTo("imported-2"));
        assertEquals(6, module.range.get(), 0);
    }

    @Test
    public void keysBelongToConfigs() {
        assertTrue(configs.create("legit"));
        configs.setKey("legit", 34);
        configs.setKey("default", 35);
        assertEquals("legit", configs.withKey(34));
        assertTrue(configs.rename("legit", "Legit"));
        assertTrue(configs.rename("default", "main"));
        assertTrue(configs.save());

        ConfigManager restarted = new ConfigManager(folder.getRoot(), Collections.<Module>singleton(module));
        restarted.loadLast();
        assertEquals("Legit", restarted.withKey(34));
        assertEquals("main", restarted.withKey(35));
        // The key moves to the other config.
        restarted.setKey("Legit", 35);
        assertEquals("Legit", restarted.withKey(35));
        assertEquals(0, restarted.getKey("main"));
        assertNull(restarted.withKey(34));
        assertTrue(restarted.delete("main"));
        restarted.setKey("Legit", 0);
        assertNull(restarted.withKey(35));
    }

    @Test
    public void publicClientKeepsPremiumModules() {
        Fake premium = new Fake("Premium");
        ConfigManager full = new ConfigManager(folder.getRoot(), Arrays.<Module>asList(module, premium));
        full.loadLast();
        premium.range.set(5.0);
        full.save();

        assertTrue(configs.load("default"));
        configs.save();
        premium.range.reset();
        assertTrue(full.load("default"));
        assertEquals(5, premium.range.get(), 0);
    }

    @Test
    public void badInputIsContained() throws Exception {
        assertFalse(configs.create("../evil"));
        assertFalse(configs.create("default"));
        assertFalse(configs.delete("default"));

        Files.write(file("odd.json").toPath(), "{\"Fake\":{\"enabled\":true,\"settings\":{\"Range\":\"x\",\"Mode\":\"Z\",\"Flag\":true}}}".getBytes("UTF-8"));
        assertTrue(configs.load("odd"));
        assertEquals(3, module.range.get(), 0);
        assertEquals("A", module.mode.get());
        assertTrue(module.isEnabled() && module.flag.get());

        Files.write(file("broken.json").toPath(), "{nope".getBytes("UTF-8"));
        assertFalse(configs.load("broken"));
        assertEquals("odd", configs.getCurrent());
        assertTrue(file("broken.json.broken").exists());
    }

    @Test
    public void aDefaultKeyIsUsedUntilTheUserClearsIt() {
        Module look = new Module("Look", Category.MISC, "") {
            @Override
            public int defaultKey() {
                return 56;
            }
        };
        configs = new ConfigManager(folder.getRoot(), Arrays.asList(module, look));
        // This file is from before the module existed.
        configs.loadLast();
        assertEquals(56, look.getKey());
        look.setKey(0);
        assertTrue(configs.save());
        assertEquals("copy", configs.importFrom("{\"name\":\"copy\",\"modules\":{}}"));
        String shared = configs.importFrom(configs.export("default"));
        assertTrue(configs.switchTo("copy"));
        assertEquals(56, look.getKey());
        assertTrue(configs.switchTo(shared));
        assertEquals(0, look.getKey());
    }
}
