package dev.claudeclient.gui;

import com.google.gson.JsonObject;
import dev.claudeclient.ClaudeClient;
import dev.claudeclient.ServerWhitelist;
import dev.claudeclient.config.ConfigManager;
import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.module.ModuleManager;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** One draggable panel per category, plus one for the configs. */
public final class ClickGui extends GuiScreen {
    private static final float GAP = 8, SECOND_ROW = 230, FOOTER = 26;

    private final ConfigManager configs;
    private final ConfigWidgets configWidgets;
    /** Draw order: the last panel is on top. */
    final List<Panel> panels = new ArrayList<>();
    private final Render2D ui = new Render2D();
    private boolean placed;

    private Panel moving;
    private float grabX, grabY;
    private Widget held, focused;

    public ClickGui(ModuleManager modules, ConfigManager configs) {
        this.configs = configs;
        for (Category category : Category.values()) {
            List<Widget> rows = new ArrayList<>();
            for (Module module : modules.all()) {
                if (module.category == category) rows.add(new ModuleRow(module));
            }
            if (!rows.isEmpty()) panels.add(new Panel(category.title, rows));
        }
        configWidgets = new ConfigWidgets(configs);
        panels.add(new Panel("Configs", configWidgets.widgets()));
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        configWidgets.refresh();
        ui.updateScale();
        if (!placed) {
            placePanels();
            placed = true;
        }
        // Keep every header reachable after a resize or after scrolling a panel off screen.
        for (Panel panel : panels) {
            panel.x = Math.max(0, Math.min(panel.x, screenWidth() - Panel.WIDTH));
            panel.y = Math.max(0, Math.min(panel.y, screenHeight() - Panel.HEADER));
        }
    }

    private void placePanels() {
        float x = GAP, y = GAP;
        for (Panel panel : panels) {
            if (x > GAP && x + Panel.WIDTH > screenWidth()) {
                x = GAP;
                y += SECOND_ROW;
            }
            panel.x = x;
            panel.y = y;
            x += Panel.WIDTH + GAP;
            try {
                JsonObject saved = configs.state.getAsJsonObject("layout").getAsJsonObject(panel.title);
                float savedX = saved.get("x").getAsFloat(), savedY = saved.get("y").getAsFloat();
                panel.open = saved.get("open").getAsBoolean();
                panel.x = savedX;
                panel.y = savedY;
            } catch (RuntimeException e) {
                // No usable saved layout for this panel: keep the default spot.
            }
        }
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        moving = null;
        held = null;
        focus(null);
        JsonObject layout = new JsonObject();
        for (Panel panel : panels) {
            JsonObject json = new JsonObject();
            json.addProperty("x", panel.x);
            json.addProperty("y", panel.y);
            json.addProperty("open", panel.open);
            layout.add(panel.title, json);
        }
        configs.state.add("layout", layout);
        configs.save();
    }

    @Override
    public void drawScreen(int ignoredX, int ignoredY, float partialTicks) {
        drawRect(0, 0, width, height, Theme.BACKDROP);
        ui.begin();
        float mouseX = mouseX(), mouseY = mouseY();
        if (moving != null) {
            moving.x = mouseX - grabX;
            moving.y = mouseY - grabY;
        }
        if (held != null) held.drag(mouseX);

        Panel top = panelAt(mouseX, mouseY);
        for (Panel panel : panels) panel.draw(ui, panel == top ? mouseX : -1, panel == top ? mouseY : -1);
        Widget hovered = top == null ? null : top.widgetAt(mouseX, mouseY);
        drawFooter(hovered == null ? null : hovered.hint());
        ui.end();
    }

    private void drawFooter(String hint) {
        float middle = screenHeight() - GAP - FOOTER / 2;
        boolean allowed = ServerWhitelist.isAllowed();
        String status = ClaudeClient.NAME + (ModuleManager.isPremium() ? " Premium" : "") + (allowed ? "" : ", paused on this server");
        float statusWidth = ui.width(ui.small, status) + 34;
        float statusLeft = screenWidth() - GAP - statusWidth;
        ui.rect(statusLeft, middle - FOOTER / 2, statusWidth, FOOTER, FOOTER / 2, Theme.WINDOW);
        ui.rect(statusLeft + 11, middle - 3.5f, 7, 7, 3.5f, allowed ? Theme.GOOD : Theme.ACCENT);
        ui.text(ui.small, status, statusLeft + 23, middle, Theme.MUTED);
        if (hint == null) return;
        ui.rect(GAP, middle - FOOTER / 2, ui.width(ui.small, hint) + 24, FOOTER, FOOTER / 2, Theme.WINDOW);
        ui.text(ui.small, hint, GAP + 12, middle, Theme.TEXT);
    }

    @Override
    protected void mouseClicked(int ignoredX, int ignoredY, int button) {
        click(mouseX(), mouseY(), button);
    }

    void click(float mouseX, float mouseY, int button) {
        focus(null);
        Panel panel = panelAt(mouseX, mouseY);
        if (panel == null) return;
        panels.remove(panel);
        panels.add(panel);
        if (panel.onHeader(mouseY)) {
            if (button == 1 || button == 0 && mouseX >= panel.x + Panel.WIDTH - 30) {
                panel.open = !panel.open;
            } else if (button == 0) {
                moving = panel;
                grabX = mouseX - panel.x;
                grabY = mouseY - panel.y;
            }
            return;
        }
        Widget widget = panel.widgetAt(mouseX, mouseY);
        if (widget == null) return;
        Widget target = widget.click(mouseX, mouseY, button);
        if (target != null && target.wantsKeys()) focus(target);
        else if (button == 0) held = target;
    }

    @Override
    protected void mouseReleased(int ignoredX, int ignoredY, int button) {
        if (button != 0) return;
        moving = null;
        held = null;
    }

    /** The wheel moves the panel under the mouse, for panels taller than the screen. */
    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        Panel panel = wheel == 0 ? null : panelAt(mouseX(), mouseY());
        if (panel != null) panel.y += Math.signum(wheel) * 28;
    }

    @Override
    protected void keyTyped(char typed, int code) throws IOException {
        if (focused == null) super.keyTyped(typed, code);
        else if (!focused.key(typed, code)) focus(null);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private void focus(Widget widget) {
        if (focused != null && focused != widget) focused.blur();
        focused = widget;
    }

    private Panel panelAt(float mouseX, float mouseY) {
        for (int i = panels.size() - 1; i >= 0; i--) {
            if (panels.get(i).contains(mouseX, mouseY)) return panels.get(i);
        }
        return null;
    }

    private float screenWidth() {
        return mc.displayWidth / ui.scale;
    }

    private float screenHeight() {
        return mc.displayHeight / ui.scale;
    }

    private float mouseX() {
        return Mouse.getX() / ui.scale;
    }

    private float mouseY() {
        return (mc.displayHeight - Mouse.getY() - 1) / ui.scale;
    }
}
