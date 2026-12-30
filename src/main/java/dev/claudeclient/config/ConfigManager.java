package dev.claudeclient.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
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
import java.util.Map;

/**
 * Named configs in {@code configs/<name>.json}, each holding every module's state, settings and key.
 * What the user changes only gets into the file with {@link #save} or {@link #saveTo}.
 * {@code client.json} remembers the selected config, the keys that load configs, and what the GUI keeps there.
 */
public final class ConfigManager {
    public static final String NAME_PATTERN = "[A-Za-z0-9_-]{1,24}";

    private static final Logger LOG = LogManager.getLogger("ClaudeClient");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** State shared by all configs. The GUI keeps its panel layout, colors and the client's own settings in here. */
    public JsonObject state = new JsonObject();

    private final Path configDir;
    private final Path stateFile;
    private final Collection<Module> modules;
    /** Every module as it was before any config was loaded. */
    private final JsonObject defaults;
    private String current = "default";
    /** Last loaded file, kept so the public client does not drop premium modules from a shared config. */
    private JsonObject loaded = new JsonObject();
    /** Every module as it was right after loading or saving, to tell what is not saved yet. */
    private JsonObject saved = new JsonObject();

    public ConfigManager(File dir, Collection<Module> modules) {
        this.configDir = dir.toPath().resolve("configs");
        this.stateFile = dir.toPath().resolve("client.json");
        this.modules = modules;
        defaults = modulesInto(new JsonObject());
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
        use(name, json);
        return true;
    }

    private void use(String name, JsonObject json) {
        loaded = json;
        current = name;
        for (Module module : modules) apply(module, object(json.get(module.name)));
        saved = modulesInto(new JsonObject());
    }

    /** Loads a config and remembers it for the next start. Changes that are not saved are gone. */
    public boolean switchTo(String name) {
        return load(name) && saveState();
    }

    /** Whether saving would change anything in the current config. */
    public boolean isChanged() {
        return !modulesInto(new JsonObject()).equals(saved);
    }

    /** Like {@link #isChanged}, but modules that were only switched on or off do not count. That happens all the time. */
    public boolean hasChangedSettings() {
        JsonObject now = modulesInto(new JsonObject());
        for (Module module : modules) {
            JsonObject before = object(saved.get(module.name)), after = object(now.get(module.name));
            if (!after.get("settings").equals(before.get("settings")) || !after.get("key").equals(before.get("key"))) return true;
        }
        return false;
    }

    /** Selects a new config in which everything is like on the first start. Changes that are not saved are gone. */
    public boolean create(String name) {
        if (!name.matches(NAME_PATTERN) || Files.exists(file(name))) return false;
        use(name, new JsonObject());
        for (Module module : modules) apply(module, object(defaults.get(module.name)));
        return save();
    }

    /** Copies a config under a free name and returns that name, or null if it did not work. */
    public String duplicate(String name) {
        JsonObject json = content(name);
        return json == null ? null : add(name, json);
    }

    /** The current config as it is right now, also what is not saved yet. Others as they are in their file. */
    private JsonObject content(String name) {
        if (!name.equalsIgnoreCase(current)) return read(file(name));
        JsonObject json = new JsonObject();
        for (Map.Entry<String, JsonElement> entry : loaded.entrySet()) json.add(entry.getKey(), entry.getValue());
        return modulesInto(json);
    }

    /** Writes a new config. When the name is taken it gets a number. */
    private String add(String name, JsonObject json) {
        for (int i = 1; i < 100; i++) {
            String free = i == 1 ? name : name.substring(0, Math.min(name.length(), 21)) + "-" + i;
            if (!Files.exists(file(free))) return write(file(free), json) ? free : null;
        }
        return null;
    }

    /** A config as text to send to someone, or null if it cannot be read. */
    public String export(String name) {
        JsonObject modules = content(name);
        if (modules == null) return null;
        JsonObject changed = new JsonObject();
        for (Module module : this.modules) {
            JsonObject json = withoutDefaults(object(modules.get(module.name)), object(defaults.get(module.name)));
            if (!json.entrySet().isEmpty()) changed.add(module.name, json);
        }
        JsonObject json = new JsonObject();
        json.addProperty("name", name);
        json.add("modules", changed);
        return ShareCode.encode(json);
    }

    /** Leaves out what loading fills in anyway, so that the text is short enough for a chat message. */
    private static JsonObject withoutDefaults(JsonObject module, JsonObject defaults) {
        JsonObject json = new JsonObject(), settings = new JsonObject();
        if (module.has("enabled") && !module.get("enabled").equals(new JsonPrimitive(false))) json.add("enabled", module.get("enabled"));
        if (module.has("key") && !module.get("key").equals(defaults.has("key") ? defaults.get("key") : new JsonPrimitive(0))) json.add("key", module.get("key"));
        for (Map.Entry<String, JsonElement> setting : object(module.get("settings")).entrySet()) {
            JsonElement usual = object(defaults.get("settings")).get(setting.getKey());
            // Unknown ones are left over from older versions.
            if (usual != null && !usual.equals(setting.getValue())) settings.add(setting.getKey(), setting.getValue());
        }
        if (!settings.entrySet().isEmpty()) json.add("settings", settings);
        return json;
    }

    /** Adds a config from {@link #export} or from the content of a config file. Never replaces one. Returns its name or null. */
    public String importFrom(String text) {
        JsonObject json = ShareCode.decode(text);
        if (json == null) return null;
        String name = "imported";
        boolean exported = json.has("modules") && json.get("modules").isJsonObject();
        if (exported) {
            JsonElement given = json.get("name");
            if (given != null && given.isJsonPrimitive() && given.getAsString().matches(NAME_PATTERN)) name = given.getAsString();
            json = object(json.get("modules"));
        }
        boolean known = exported;
        for (Module module : modules) known |= object(json.get(module.name)).has("settings");
        return known ? add(name, json) : null;
    }

    public boolean rename(String from, String to) {
        if (from.equals(to)) return true;
        // When only the case changes, Windows finds the old file under the new name. That is not a conflict.
        boolean taken = list().contains(to) || Files.exists(file(to)) && !from.equalsIgnoreCase(to);
        // Files.move would ignore a change of case.
        if (!to.matches(NAME_PATTERN) || taken || !file(from).toFile().renameTo(file(to).toFile())) return false;
        int key = getKey(from);
        setKey(from, 0);
        setKey(to, key);
        if (from.equalsIgnoreCase(current)) current = to;
        return saveState();
    }

    /** The key that loads a config in the game, 0 when there is none. */
    public int getKey(String name) {
        JsonElement key = object(state.get("keys")).get(name);
        return key != null && key.isJsonPrimitive() && key.getAsJsonPrimitive().isNumber() ? key.getAsInt() : 0;
    }

    /** A key loads one config, so another one with the same key loses it. */
    public void setKey(String name, int key) {
        String other = key == 0 ? null : withKey(key);
        JsonObject keys = object(state.get("keys"));
        if (other != null) keys.remove(other);
        keys.remove(name);
        if (key != 0) keys.addProperty(name, key);
        state.add("keys", keys);
    }

    /** All keys that load a config. */
    public List<Integer> getKeys() {
        List<Integer> keys = new ArrayList<>();
        for (Map.Entry<String, JsonElement> entry : object(state.get("keys")).entrySet()) keys.add(getKey(entry.getKey()));
        return keys;
    }

    /** The config that a key loads, or null. */
    public String withKey(int key) {
        for (Map.Entry<String, JsonElement> entry : object(state.get("keys")).entrySet()) {
            if (getKey(entry.getKey()) == key) return entry.getKey();
        }
        return null;
    }

    /** How many modules are switched on in a config. */
    public int countEnabled(String name) {
        int enabled = 0;
        if (name.equalsIgnoreCase(current)) {
            for (Module module : modules) enabled += module.isEnabled() ? 1 : 0;
            return enabled;
        }
        JsonObject json = read(file(name));
        if (json == null) return 0;
        for (Module module : modules) {
            JsonElement value = object(json.get(module.name)).get("enabled");
            if (value != null && value.isJsonPrimitive() && value.getAsBoolean()) enabled++;
        }
        return enabled;
    }

    /** Deletes a config. The selected one cannot be deleted. */
    public boolean delete(String name) {
        if (!name.matches(NAME_PATTERN) || name.equalsIgnoreCase(current)) return false;
        setKey(name, 0);
        try {
            return Files.deleteIfExists(file(name));
        } catch (IOException e) {
            LOG.error("Could not delete config " + name, e);
            return false;
        }
    }

    public boolean save() {
        return saveTo(current);
    }

    /** Overwrites a config with everything as it is now, and selects it. */
    public boolean saveTo(String name) {
        if (!name.matches(NAME_PATTERN) || !write(file(name), modulesInto(loaded))) return false;
        current = name;
        saved = modulesInto(new JsonObject());
        return saveState();
    }

    private JsonObject modulesInto(JsonObject json) {
        for (Module module : modules) json.add(module.name, toJson(module));
        return json;
    }

    /** Saves what is the same for all configs. */
    public boolean saveState() {
        state.addProperty("config", current);
        return write(stateFile, state);
    }

    private Path file(String name) {
        return configDir.resolve(name + ".json");
    }

    private static JsonObject toJson(Module module) {
        JsonObject json = new JsonObject();
        json.addProperty("enabled", module.isEnabled());
        json.addProperty("key", module.getKey());
        json.add("settings", toJson(module.getSettings()));
        return json;
    }

    public static JsonObject toJson(List<Setting<?>> settings) {
        JsonObject json = new JsonObject();
        for (Setting<?> setting : settings) json.add(setting.name, setting.toJson());
        return json;
    }

    private static void apply(Module module, JsonObject json) {
        module.setEnabled(false);
        module.setKey(module.defaultKey());
        try {
            if (json.has("enabled")) module.setEnabled(json.get("enabled").getAsBoolean());
            if (json.has("key")) module.setKey(json.get("key").getAsInt());
        } catch (RuntimeException e) {
            LOG.warn("Bad state for module {}: {}", module.name, e.toString());
        }
        apply(module.name, module.getSettings(), json.get("settings"));
    }

    /** Anything missing or unusable goes back to its default. The owner is only for the log. */
    public static void apply(String owner, List<Setting<?>> settings, JsonElement values) {
        JsonObject json = object(values);
        for (Setting<?> setting : settings) {
            setting.reset();
            if (!json.has(setting.name)) continue;
            try {
                setting.fromJson(json.get(setting.name));
            } catch (RuntimeException e) {
                LOG.warn("Bad value for {}.{}: {}", owner, setting.name, e.toString());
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
