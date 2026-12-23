package dev.claudeclient.module.impl;

import dev.claudeclient.ClaudeClient;
import dev.claudeclient.gui.Theme;
import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.ModeSetting;
import dev.claudeclient.setting.NumberSetting;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

public final class Hud extends Module {
    private final ModeSetting side = add(new ModeSetting("Side", "Right", "Left", "Right"));
    private final BooleanSetting background = add(new BooleanSetting("Background", true));
    private final NumberSetting margin = add(new NumberSetting("Margin", 2, 0, 20, 1));

    public Hud() {
        super("HUD", Category.RENDER, "Lists the active modules on screen.");
        setEnabled(true);
    }

    @SubscribeEvent
    public void onRender(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT || mc.gameSettings.showDebugInfo) return;
        FontRenderer font = mc.fontRendererObj;
        List<String> names = new ArrayList<>();
        for (Module module : ClaudeClient.modules.all()) {
            if (module.isActive() && module != this && module.showInHud.get()) names.add(module.name);
        }
        names.sort((a, b) -> font.getStringWidth(b) - font.getStringWidth(a));

        boolean right = side.is("Right");
        int y = margin.get().intValue();
        for (String name : names) {
            int width = font.getStringWidth(name);
            int x = right ? event.resolution.getScaledWidth() - width - margin.get().intValue() - 3 : margin.get().intValue() + 3;
            if (background.get()) Gui.drawRect(x - 3, y, x + width + 3, y + 11, Theme.PANEL);
            font.drawStringWithShadow(name, x, y + 2, Theme.ACCENT);
            y += 11;
        }
    }
}
