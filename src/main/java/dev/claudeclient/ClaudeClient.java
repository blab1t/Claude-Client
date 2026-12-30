package dev.claudeclient;

import dev.claudeclient.config.ConfigManager;
import dev.claudeclient.gui.ClickGui;
import dev.claudeclient.gui.Toast;
import dev.claudeclient.module.Module;
import dev.claudeclient.module.ModuleManager;
import dev.claudeclient.setting.KeySetting;
import dev.claudeclient.setting.Setting;
import dev.claudeclient.update.Updater;
import dev.claudeclient.util.Controllers;
import dev.claudeclient.util.Keys;
import dev.claudeclient.util.Look;
import dev.claudeclient.util.TimerAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;

import java.io.File;
import java.util.HashSet;
import java.util.Set;

@Mod(modid = "claudeclient", useMetadata = true, clientSideOnly = true, acceptedMinecraftVersions = "[1.8.9]")
public final class ClaudeClient {
    public static final String NAME = "ClaudeClient";

    public static ModuleManager modules;
    public static ConfigManager configs;
    private static int openGuiKeyCode = Keyboard.KEY_RSHIFT;

    private final KeyBinding openGui = new KeyBinding("Open ClickGUI", Keyboard.KEY_RSHIFT, NAME);
    private ClickGui clickGui;
    private boolean inWorld;

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        openGuiKeyCode = openGui.getKeyCode();
        File folder = new File(Minecraft.getMinecraft().mcDataDir, "claudeclient");
        modules = new ModuleManager();
        configs = new ConfigManager(folder, modules.all());
        configs.loadLast();
        clickGui = new ClickGui(modules, configs);
        ClientRegistry.registerKeyBinding(openGui);
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new Look());
        MinecraftForge.EVENT_BUS.register(new Toast());
        Updater.start(Loader.instance().activeModContainer(), folder.toPath().resolve("update"));
    }

    public static boolean isOpenGuiKeyDown() {
        return openGuiKeyCode > 0 && Keyboard.isKeyDown(openGuiKeyCode);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        modules.refresh(ServerWhitelist.isAllowed());
        readControllers();
    }

    private void readControllers() {
        Set<Integer> codes = new HashSet<>(configs.getKeys());
        for (Module module : modules.all()) {
            codes.add(module.getKey());
            for (Setting<?> setting : module.getSettings()) if (setting instanceof KeySetting) codes.add(((KeySetting) setting).get());
        }
        Controllers.watch(codes);
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer != null && !inWorld) Controllers.search();
        inWorld = mc.thePlayer != null;
        // Like keys, they only count while no screen is open and the game is in front.
        boolean counts = inWorld && mc.currentScreen == null && Display.isActive();
        for (Integer code = Controllers.nextPress(); code != null; code = Controllers.nextPress()) if (counts) press(code);
    }

    /** Keeps the custom GUI key responsive even when a Timer setting is below 1.0. */
    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START && isOpenGuiKeyDown()) {
            TimerAccess.setSpeed(1.0f);
        }
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent event) {
        if (openGui.isPressed()) {
            Minecraft.getMinecraft().displayGuiScreen(clickGui);
            return;
        }
        int key = Keyboard.getEventKey();
        if (key != Keyboard.KEY_NONE && Keyboard.getEventKeyState() && !Keyboard.isRepeatEvent()) press(key);
    }

    @SubscribeEvent
    public void onMouse(InputEvent.MouseInputEvent event) {
        if (openGui.isPressed()) {
            Minecraft.getMinecraft().displayGuiScreen(clickGui);
            return;
        }
        int button = Mouse.getEventButton();
        if (button >= 0 && Mouse.getEventButtonState()) press(Keys.ofMouse(button));
    }

    /** Does what the user bound to a key, a mouse button or a part of a controller. */
    private void press(int key) {
        for (Module module : modules.all()) {
            for (Setting<?> setting : module.getSettings()) {
                if (module.isActive() && setting instanceof KeySetting && ((KeySetting) setting).get() == key) ((KeySetting) setting).press();
            }
            if (module.getKey() == key) module.keyPressed();
        }
        String config = configs.withKey(key);
        if (config == null) return;
        // Loading the current one again would only throw away what is not saved.
        boolean current = config.equalsIgnoreCase(configs.getCurrent()), lost = !current && configs.hasChangedSettings();
        if (current || configs.switchTo(config)) Toast.show("Config " + config + (lost ? ", unsaved changes are gone" : ""));
    }
}
