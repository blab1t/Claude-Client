package dev.claudeclient;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import dev.claudeclient.module.Module;
import dev.claudeclient.module.ModuleManager;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.ColorSetting;
import dev.claudeclient.setting.ModeSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.setting.Setting;
import org.junit.Test;

import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.Assert.assertTrue;

/** Writes {@code web/modules.js}, so that the config wizard on the website always knows the modules of this version. */
public class WizardModulesTest {
    @Test
    public void writeModules() throws Exception {
        JsonArray modules = new JsonArray();
        for (Module module : new ModuleManager().all()) {
            // The page is public. Whatever does not come from the public source set must never get into it.
            if (source(module.getClass()).equals(source(Module.class))) modules.add(describe(module));
        }
        assertTrue(modules.size() > 20);
        String json = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(modules);
        Path file = Paths.get("web", "modules.js");
        Files.createDirectories(file.getParent());
        Files.write(file, ("// Written by WizardModulesTest on every build. Do not edit.\nvar MODULES = " + json + ";\n").getBytes(StandardCharsets.UTF_8));
    }

    private static URL source(Class<?> type) {
        return type.getProtectionDomain().getCodeSource().getLocation();
    }

    private static JsonObject describe(Module module) {
        JsonObject json = new JsonObject();
        json.addProperty("name", module.name);
        json.addProperty("category", module.category.name());
        json.addProperty("description", module.description);
        JsonArray settings = new JsonArray();
        for (Setting<?> setting : module.getSettings()) {
            JsonObject described = describe(setting);
            if (described == null) continue;
            JsonObject when = shownWhen(module, setting);
            if (!when.entrySet().isEmpty()) described.add("shownWhen", when);
            settings.add(described);
        }
        json.add("settings", settings);
        return json;
    }

    /** Null for kinds the page cannot offer, such as keys. */
    private static JsonObject describe(Setting<?> setting) {
        JsonObject json = new JsonObject();
        json.addProperty("name", setting.name);
        json.addProperty("description", setting.getDescription());
        json.add("value", setting.toJson());
        if (setting instanceof NumberSetting) {
            NumberSetting number = (NumberSetting) setting;
            json.addProperty("type", "number");
            json.addProperty("min", number.min);
            json.addProperty("max", number.max);
            json.addProperty("step", number.step);
        } else if (setting instanceof ModeSetting) {
            json.addProperty("type", "mode");
            JsonArray modes = new JsonArray();
            for (String mode : ((ModeSetting) setting).modes) modes.add(new JsonPrimitive(mode));
            json.add("modes", modes);
        } else if (setting instanceof BooleanSetting) {
            json.addProperty("type", "boolean");
        } else if (setting instanceof ColorSetting) {
            json.addProperty("type", "color");
        } else {
            return null;
        }
        return json;
    }

    /** Tries every switch and mode of the module: which of their values show this setting? */
    private static JsonObject shownWhen(Module module, Setting<?> setting) {
        JsonObject when = new JsonObject();
        for (Setting<?> other : module.getSettings()) {
            JsonArray values = new JsonArray();
            if (other instanceof ModeSetting) {
                for (String mode : ((ModeSetting) other).modes) values.add(new JsonPrimitive(mode));
            } else if (other instanceof BooleanSetting) {
                values.add(new JsonPrimitive(true));
                values.add(new JsonPrimitive(false));
            } else {
                continue;
            }
            JsonArray shown = new JsonArray();
            for (JsonElement value : values) {
                other.fromJson(value);
                if (setting.isShown()) shown.add(value);
            }
            other.reset();
            if (shown.size() > 0 && shown.size() < values.size()) when.add(other.name, shown);
        }
        return when;
    }
}
