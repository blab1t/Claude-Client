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

/** One block in the colors of the click GUI, a line per module. Lines slide in and out as modules are toggled. */
public final class Hud extends Module {
    private static final float ROW = 12, PADDING = 4, BAR = 1.5f, RADIUS = 4;

    private final ModeSetting side = add(new ModeSetting("Side", "Right", "Left", "Right"),
            "Which side of the screen the list is on.");
    private final BooleanSetting background = add(new BooleanSetting("Background", true),
            "Puts the names on a dark block like in this menu.");
    private final NumberSetting size = add(new NumberSetting("Size %", 90, 50, 150, 10),
            "How big the list is.");
    private final NumberSetting margin = add(new NumberSetting("Margin", 8, 0, 60, 1),
            "How far the list is from the edge of the screen.");
    private final ModeSetting preset = add(new ModeSetting("Presets", "Default", "Default", "Grayscale"),
            "Chooses the HUD color preset.");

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
        rows.sort((a, b) -> Float.compare(width(b), width(a)));
        // Letters reach into the next line, so all backgrounds come first.
        if (background.get()) drawBlock(rows);
        float y = top();
        int row = 0;
        for (Module module : rows) {
            float in = shown.get(module);
            drawName(module, y, in, row++);
            y += ui.pixels(ROW) * in;
        }
        ui.end();
    }

    private float top() {
        return ui.pixels(margin.get().floatValue());
    }

    private float width(Module module) {
        return textWidth(label(module)) + PADDING * 2 + BAR;
    }

    private String label(Module module) {
        String info = module.info();
        return info == null || info.isEmpty() ? module.name : module.name + " " + info;
    }

    private boolean ravenFont() {
        return preset.is("Grayscale");
    }

    private float textWidth(String text) {
        return ravenFont() ? mc.fontRendererObj.getStringWidth(text) / ui.pixelScale() : ui.width(ui.regular, text);
    }

    /** Left end of a line that has slid in that far. */
    private float left(Module module, float in) {
        float width = width(module), edge = margin.get().floatValue(), outside = (width + edge) * (1 - in);
        return side.is("Right") ? ui.screenWidth() - edge - width + outside : edge - outside;
    }

    /** One shape out of all lines. Only the corners that stick out are round. */
    private void drawBlock(List<Module> rows) {
        float y = top(), height = ui.pixels(ROW);
        for (int i = 0; i < rows.size(); i++) {
            float in = shown.get(rows.get(i)), width = width(rows.get(i)), x = left(rows.get(i), in);
            float corner = i + 1 == rows.size() ? RADIUS : Math.min(RADIUS, width - width(rows.get(i + 1)));
            float above = i == 0 ? 0 : RADIUS;
            ui.clip(x, y, width, height);
            ui.rect(side.is("Right") ? x : x - RADIUS, y - above, width + RADIUS, height + above + ui.pixels(1), corner, Theme.fade(Theme.WINDOW, 0.88f * in));
            ui.unclip();
            y += height * in;
        }
    }

    private int presetColor(int row) {
        if (!preset.is("Grayscale")) return Theme.ACCENT;
        double phase = System.currentTimeMillis() / 1.0E8 * 200000.0 + row * 0.55;
        float blend = (float) ((Math.sin(phase) + 1.0) * 0.5);
        return Theme.mix(0xFFF0F0F0, 0xFF6E6E6E, blend);
    }

    private void drawName(Module module, float y, float in, int row) {
        boolean right = side.is("Right");
        float x = left(module, in), height = ui.pixels(ROW);
        int color = presetColor(row);
        int textColor = preset.is("Grayscale") ? color : Theme.TEXT;
        ui.rect(right ? x + width(module) - BAR : x, y, BAR, height, 0, Theme.fade(color, in));
        // Letters sit a bit low in their line.
        float textX = right ? x + PADDING : x + PADDING + BAR, middle = y + height / 2 - 0.8f;
        String text = label(module);
        if (ravenFont()) {
            int argb = Theme.fade(textColor, in);
            int drawX = Math.round(textX * ui.pixelScale());
            int drawY = Math.round(middle * ui.pixelScale() - 4.5f * ui.pixelScale());
            mc.fontRendererObj.drawStringWithShadow(text, drawX, drawY, argb);
        } else if (background.get()) {
            ui.text(ui.regular, text, textX, middle, Theme.fade(textColor, in));
        } else {
            ui.shadowText(ui.regular, text, textX + textWidth(text) / 2, middle, Theme.fade(textColor, in));
        }
    }
}
