package dev.claudeclient.module;

import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.Setting;
import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Base for every feature. While a module is active it is registered on the Forge event bus, so public
 * {@code @SubscribeEvent} methods in public subclasses just work.
 *
 * <p>"Enabled" is what the user chose; "active" is enabled and allowed by the server whitelist.
 */
public abstract class Module {
    protected static final Minecraft mc = Minecraft.getMinecraft();

    public final String name;
    public final String description;
    public final Category category;

    private final List<Setting<?>> settings = new ArrayList<>();
    public final BooleanSetting showInHud = add(new BooleanSetting("Show in HUD", true), "Shows this module in the list on your screen.");
    private boolean enabled;
    private boolean active;
    private int key = defaultKey();

    protected Module(String name, Category category, String description) {
        this.name = name;
        this.category = category;
        this.description = description;
    }

    protected final <S extends Setting<?>> S add(S setting) {
        settings.add(setting);
        return setting;
    }

    /** @param description a short sentence the GUI shows when the setting is right-clicked */
    protected final <S extends Setting<?>> S add(S setting, String description) {
        setting.setDescription(description);
        return add(setting);
    }

    /** Short value shown behind the name in the HUD, or null for none. */
    public String info() { return null; }

    /** The key for everyone who has not chosen one, 0 for none. */
    public int defaultKey() { return 0; }

    /** What the module's key does in the game. */
    public void keyPressed() {
        toggle();
    }

    /** Runs when the module becomes active. The player and world exist. */
    protected void onEnable() {}

    /** Runs when the module stops being active. The player and world may already be null. */
    protected void onDisable() {}

    /** Applies the user's choice and the whitelist. Called every tick by {@link ModuleManager}. */
    final void refresh(boolean allowed) {
        boolean shouldBeActive = enabled && allowed;
        if (shouldBeActive == active) return;
        active = shouldBeActive;
        if (active) {
            MinecraftForge.EVENT_BUS.register(this);
            onEnable();
        } else {
            MinecraftForge.EVENT_BUS.unregister(this);
            onDisable();
        }
    }

    public final void toggle() {
        enabled = !enabled;
    }

    public final void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public final boolean isEnabled() {
        return enabled;
    }

    public final boolean isActive() {
        return active;
    }

    /** A code of {@link dev.claudeclient.util.Keys}, 0 when unbound. */
    public final int getKey() {
        return key;
    }

    public final void setKey(int key) {
        this.key = key;
    }

    public final List<Setting<?>> getSettings() {
        return Collections.unmodifiableList(settings);
    }
}
