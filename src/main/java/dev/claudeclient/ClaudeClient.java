package dev.claudeclient;

import dev.claudeclient.config.ConfigManager;
import dev.claudeclient.gui.ClickGui;
import dev.claudeclient.gui.Toast;
import dev.claudeclient.module.Module;
import dev.claudeclient.module.ModuleManager;
import dev.claudeclient.update.Updater;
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

import java.io.File;

@Mod(modid = "claudeclient", useMetadata = true, clientSideOnly = true, acceptedMinecraftVersions = "[1.8.9]")
public final class ClaudeClient {
    public static final String NAME = "ClaudeClient";

    public static ModuleManager modules;
    public static ConfigManager configs;
    private static int openGuiKeyCode = Keyboard.KEY_RSHIFT;

    private final KeyBinding openGui = new KeyBinding("Open ClickGUI", Keyboard.KEY_RSHIFT, NAME);
    private ClickGui clickGui;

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
        if (event.phase == TickEvent.Phase.START) modules.refresh(ServerWhitelist.isAllowed());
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
        if (key == Keyboard.KEY_NONE || !Keyboard.getEventKeyState() || Keyboard.isRepeatEvent()) return;
        for (Module module : modules.all()) {
            if (module.getKey() == key) module.toggle();
        }
        String config = configs.withKey(key);
        if (config == null) return;
        // Loading the current one again would only throw away what is not saved.
        boolean current = config.equalsIgnoreCase(configs.getCurrent()), lost = !current && configs.hasChangedSettings();
        if (current || configs.switchTo(config)) Toast.show("Config " + config + (lost ? ", unsaved changes are gone" : ""));
    }
}
