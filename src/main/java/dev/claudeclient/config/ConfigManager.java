package dev.claudeclient.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.Setting;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Named configs in {@code configs/<name>.json}, each holding every module's state, settings and key.
 * {@code client.json} remembers the selected config and the GUI layout.
 */
public final class ConfigManager {
    public static final String NAME_PATTERN = "[A-Za-z0-9_-]{1,24}";

    private static final Logger LOG = LogManager.getLogger("ClaudeClient");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** State shared by all configs. The GUI keeps its panel layout in here. */
    public JsonObject state = new JsonObject();

    private final Path configDir;
    private final Path stateFile;
    private final Collection<Module> modules;
    private String current = "default";
    /** Last loaded file, kept so the public client does not drop premium modules from a shared config. */
    private JsonObject loaded = new JsonObject();

    public ConfigManager(File dir, Collection<Module> modules) {
        this.configDir = dir.toPath().resolve("configs");
        this.stateFile = dir.toPath().resolve("client.json");
        this.modules = modules;
    }

    public void loadLast() {
        JsonObject saved = read(stateFile);
        if (saved != null) state = saved;
        String last = state.has("config") && state.get("config").isJsonPrimitive() ? state.get("config").getAsString() : current;
        if (!load(last) && !load("default")) save();
    }

    public String getCurrent() {
        return current;
    }

    public List<String> list() {
        List<String> names = new ArrayList<>();
        File[] files = configDir.toFile().listFiles();
        if (files == null) return names;
        for (File file : files) {
            String name = file.getName();
            if (!name.endsWith(".json")) continue;
            name = name.substring(0, name.length() - ".json".length());
            if (name.matches(NAME_PATTERN)) names.add(name);
        }
        names.sort(String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    /** Applies a config. Anything it does not mention goes back to its default. */
    public boolean load(String name) {
        if (!name.matches(NAME_PATTERN)) return false;
        JsonObject json = read(file(name));
        if (json == null) return false;
        loaded = json;
        current = name;
        for (Module module : modules) apply(module, object(json.get(module.name)));
        return true;
    }

    /** Saves the current config, then loads another one. */
    public boolean switchTo(String name) {
        save();
        return load(name) && saveState();
    }

    /** Copies the current setup into a new config and selects it. */
    public boolean create(String name) {
        if (!name.matches(NAME_PATTERN) || Files.exists(file(name))) return false;
        save();
        current = name;
        return save();
    }

    /** Deletes a config. The selected one cannot be deleted. */
    public boolean delete(String name) {
        if (!name.matches(NAME_PATTERN) || name.equalsIgnoreCase(current)) return false;
        try {
            return Files.deleteIfExists(file(name));
        } catch (IOException e) {
            LOG.error("Could not delete config " + name, e);
            return false;
        }
    }

    public boolean save() {
        for (Module module : modules) loaded.add(module.name, toJson(module));
        return write(file(current), loaded) && saveState();
    }

    private boolean saveState() {
        state.addProperty("config", current);
        return write(stateFile, state);
    }

    private Path file(String name) {
        return configDir.resolve(name + ".json");
    }

    private static JsonObject toJson(Module module) {
        JsonObject settings = new JsonObject();
        for (Setting<?> setting : module.getSettings()) settings.add(setting.name, setting.toJson());
        JsonObject json = new JsonObject();
        json.addProperty("enabled", module.isEnabled());
        json.addProperty("key", module.getKey());
        json.add("settings", settings);
        return json;
    }

    private static void apply(Module module, JsonObject json) {
        module.setEnabled(false);
        module.setKey(0);
        try {
            if (json.has("enabled")) module.setEnabled(json.get("enabled").getAsBoolean());
            if (json.has("key")) module.setKey(json.get("key").getAsInt());
        } catch (RuntimeException e) {
            LOG.warn("Bad state for module {}: {}", module.name, e.toString());
        }
        JsonObject settings = object(json.get("settings"));
        for (Setting<?> setting : module.getSettings()) {
            setting.reset();
            if (!settings.has(setting.name)) continue;
            try {
                setting.fromJson(settings.get(setting.name));
            } catch (RuntimeException e) {
                LOG.warn("Bad value for {}.{}: {}", module.name, setting.name, e.toString());
            }
        }
    }

    private static JsonObject object(JsonElement json) {
        return json != null && json.isJsonObject() ? json.getAsJsonObject() : new JsonObject();
    }

    /** Returns null when the file is missing or unreadable. A corrupt file is kept as {@code <file>.broken}. */
    private static JsonObject read(Path file) {
        if (!Files.exists(file)) return null;
        try {
            return new JsonParser().parse(new String(Files.readAllBytes(file), StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            LOG.error("Could not read " + file, e);
        } catch (JsonParseException | IllegalStateException e) {
            LOG.error("Corrupt file " + file + ", keeping it as .broken", e);
            try {
                Files.move(file, file.resolveSibling(file.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException moveError) {
                LOG.error("Could not move " + file, moveError);
            }
        }
        return null;
    }

    /** Writes to a temp file first so a crash cannot leave half a config behind. */
    private static boolean write(Path file, JsonObject json) {
        try {
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.write(temp, GSON.toJson(json).getBytes(StandardCharsets.UTF_8));
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            LOG.error("Could not write " + file, e);
            return false;
        }
    }
}
