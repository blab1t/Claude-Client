package dev.claudeclient.module.impl;

import dev.claudeclient.ClaudeClient;
import dev.claudeclient.gui.Render2D;
import dev.claudeclient.gui.Theme;
import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.ModeSetting;
import dev.claudeclient.setting.NumberSetting;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Rows like the ones in the click GUI. They slide in and out as modules are toggled. */
public final class Hud extends Module {
    private static final float ROW = 13, GAP = 1, PADDING = 5, BAR = 2;

    private final ModeSetting side = add(new ModeSetting("Side", "Right", "Left", "Right"),
            "Which side of the screen the list is on.");
    private final BooleanSetting background = add(new BooleanSetting("Background", true),
            "Puts each name on a row like in this menu.");
    private final NumberSetting size = add(new NumberSetting("Size %", 90, 50, 150, 10),
            "How big the list is.");
    private final NumberSetting margin = add(new NumberSetting("Margin", 8, 0, 60, 1),
            "How far the list is from the edge of the screen.");

    private final Render2D ui = new Render2D();
    /** How far each module has slid in, from 0 to 1. */
    private final Map<Module, Float> shown = new HashMap<>();

    public Hud() {
        super("HUD", Category.RENDER, "Lists the active modules on screen.");
        setEnabled(true);
    }

    @SubscribeEvent
    public void onRender(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT || mc.gameSettings.showDebugInfo) return;
        ui.zoom = size.get().floatValue() / 100;
        ui.begin();
        List<Module> rows = new ArrayList<>();
        for (Module module : ClaudeClient.modules.all()) {
            boolean listed = module.isActive() && module != this && module.showInHud.get();
            float in = ui.approach(shown.getOrDefault(module, 0f), listed ? 1 : 0);
            shown.put(module, in);
            if (in > 0) rows.add(module);
        }
        rows.sort((a, b) -> Float.compare(ui.width(ui.small, b.name), ui.width(ui.small, a.name)));
        float y = margin.get().floatValue();
        for (Module module : rows) {
            float in = shown.get(module);
            drawRow(module.name, y, in);
            y += (ROW + GAP) * in;
        }
        ui.end();
    }

    private void drawRow(String name, float y, float in) {
        boolean right = side.is("Right");
        float width = ui.width(ui.small, name) + PADDING * 2 + BAR + 2, edge = margin.get().floatValue();
        float outside = (width + edge) * (1 - in);
        float x = right ? ui.screenWidth() - edge - width + outside : edge - outside;
        if (background.get()) ui.rect(x, y, width, ROW, 4, Theme.fade(Theme.WINDOW, 0.88f * in));
        ui.rect(right ? x + width - 3 - BAR : x + 3, y + 3, BAR, ROW - 6, BAR / 2, Theme.fade(Theme.ACCENT, in));
        // Letters sit a bit low in their line.
        float textX = right ? x + PADDING : x + PADDING + BAR + 2, middle = y + ROW / 2 - 0.7f;
        if (background.get()) ui.text(ui.small, name, textX, middle, Theme.fade(Theme.TEXT, in));
        else ui.shadowText(ui.small, name, textX + ui.width(ui.small, name) / 2, middle, Theme.fade(Theme.TEXT, in));
    }
}
