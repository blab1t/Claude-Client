package dev.claudeclient.gui;

import com.google.gson.JsonObject;
import dev.claudeclient.ClaudeClient;
import dev.claudeclient.ServerWhitelist;
import dev.claudeclient.config.ConfigManager;
import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.module.ModuleManager;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.setting.Setting;
import dev.claudeclient.update.Updater;
import dev.claudeclient.util.Controllers;
import dev.claudeclient.util.Input;
import dev.claudeclient.util.Keys;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.MovementInput;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** One draggable panel per category, plus one each for the configs, the colors and the client itself. */
public final class ClickGui extends GuiScreen {
    private static final float GAP = Panel.GAP, WHEEL_STEP = 34;
    private static final BooleanSetting walk = new BooleanSetting("Walk in this menu", true);
    private static final NumberSetting size = new NumberSetting("Menu size %", 100, 60, 160, 5);
    /** Settings that are the same for all configs. */
    private static final List<Setting<?>> CLIENT = Arrays.asList(size, walk, Updater.enabled);

    static {
        walk.setDescription("Your keys for walking, jumping and sneaking keep working while this menu is open.");
        size.setDescription("How big this menu is. It changes when you let go of the slider.");
    }

    private final ConfigManager configs;
    private final ConfigWidgets configWidgets;
    /** Draw order: the last panel is on top. */
    final List<Panel> panels = new ArrayList<>();
    private final Render2D ui = new Render2D();
    private boolean placed;
    /** How much closer together the panels are than the user put them, so that all of them fit next to each other. */
    private float squeeze = 1;

    /** Walks like vanilla. Other mods change vanilla's class so that nobody moves while a screen is open. */
    private final MovementInput walking = new MovementInput() {
        @Override
        public void updatePlayerMoveState() {
            GameSettings keys = mc.gameSettings;
            sneak = keys.keyBindSneak.isKeyDown();
            jump = keys.keyBindJump.isKeyDown();
            float speed = sneak ? 0.3f : 1;
            moveForward = speed * ((keys.keyBindForward.isKeyDown() ? 1 : 0) - (keys.keyBindBack.isKeyDown() ? 1 : 0));
            moveStrafe = speed * ((keys.keyBindLeft.isKeyDown() ? 1 : 0) - (keys.keyBindRight.isKeyDown() ? 1 : 0));
        }
    };
    /** What moves the player while this menu is closed. */
    private MovementInput usual;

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
        panels.add(new Panel("Colors", ColorPanel.widgets()));
        List<Widget> client = new ArrayList<>();
        for (Setting<?> setting : CLIENT) client.add(SettingWidgets.row(setting));
        client.add(new Note(Updater::status));
        panels.add(new Panel("Client", Collections.<Widget>singletonList(new Rows(client))));
        ConfigManager.apply("theme", Theme.SETTINGS, configs.state.get("theme"));
        ConfigManager.apply("client", CLIENT, configs.state.get("client"));
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        configWidgets.refresh();
        ui.zoom = size.get().floatValue() / 100;
        ui.updateScale();
        if (!placed) {
            placePanels();
            placed = true;
        }
        fitPanels();
    }

    /** Keeps every header reachable, whatever size the window and the menu have. */
    private void fitPanels() {
        float right = 1;
        for (Panel panel : panels) right = Math.max(right, panel.wantedX);
        squeeze = Math.min(1, Math.max(0, screenWidth() - Panel.WIDTH) / right);
        for (Panel panel : panels) {
            panel.x = Math.max(0, panel.wantedX * squeeze);
            panel.y = Math.max(0, Math.min(panel.wantedY, screenHeight() - Panel.HEADER));
        }
    }

    private void placePanels() {
        List<Panel> placed = new ArrayList<>(), unplaced = new ArrayList<>();
        for (Panel panel : panels) (loadPosition(panel) ? placed : unplaced).add(panel);
        for (Panel panel : unplaced) {
            // The highest free spot in any column.
            panel.y = Float.MAX_VALUE;
            for (float x = GAP; x == GAP || x + Panel.WIDTH <= screenWidth(); x += Panel.WIDTH + GAP) {
                float y = GAP;
                for (Panel other : placed) {
                    if (Math.abs(other.x - x) < Panel.WIDTH) y = Math.max(y, other.y + other.height() + GAP);
                }
                if (y >= panel.y) continue;
                panel.x = x;
                panel.y = y;
            }
            placed.add(panel);
        }
        for (Panel panel : panels) {
            panel.wantedX = panel.x;
            panel.wantedY = panel.y;
        }
    }

    private boolean loadPosition(Panel panel) {
        try {
            JsonObject saved = configs.state.getAsJsonObject("layout").getAsJsonObject(panel.title);
            float x = saved.get("x").getAsFloat(), y = saved.get("y").getAsFloat();
            panel.open = saved.get("open").getAsBoolean();
            panel.x = x;
            panel.y = y;
            return true;
        } catch (RuntimeException e) {
            // No usable saved layout for this panel.
            return false;
        }
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        moving = null;
        held = null;
        focus(null);
        passKeys(walk.get());
        if (mc.thePlayer != null && mc.thePlayer.movementInput == walking) mc.thePlayer.movementInput = usual;
        JsonObject layout = new JsonObject();
        for (Panel panel : panels) {
            JsonObject json = new JsonObject();
            json.addProperty("x", panel.wantedX);
            json.addProperty("y", panel.wantedY);
            json.addProperty("open", panel.open);
            layout.add(panel.title, json);
        }
        configs.state.add("layout", layout);
        configs.state.add("theme", ConfigManager.toJson(Theme.SETTINGS));
        configs.state.add("client", ConfigManager.toJson(CLIENT));
        configs.saveState();
        if (configs.hasChangedSettings()) Toast.show("Config " + configs.getCurrent() + " has unsaved changes");
    }

    @Override
    public void updateScreen() {
        int pressed = Controllers.heard();
        if (pressed != 0 && focused != null && focused.press(pressed)) focus(null);
        passKeys(walk.get() && focused == null);
        if (!walk.get() || mc.thePlayer == null || mc.thePlayer.movementInput == walking) return;
        usual = mc.thePlayer.movementInput;
        mc.thePlayer.movementInput = walking;
    }

    /** The game only gets keys while no screen is open, so this one passes on those that move the player. */
    private void passKeys(boolean allowed) {
        GameSettings keys = mc.gameSettings;
        for (KeyBinding key : new KeyBinding[]{keys.keyBindForward, keys.keyBindBack, keys.keyBindLeft, keys.keyBindRight, keys.keyBindJump, keys.keyBindSneak}) {
            Input.hold(key, allowed && Input.isHeld(key));
        }
    }

    @Override
    public void drawScreen(int ignoredX, int ignoredY, float partialTicks) {
        drawRect(0, 0, width, height, Theme.BACKDROP);
        float zoom = size.get().floatValue() / 100;
        // Not while the slider is dragged, or it would move away under the mouse.
        if (held == null && ui.zoom != zoom) {
            ui.zoom = zoom;
            ui.updateScale();
            fitPanels();
        }
        ui.begin();
        float mouseX = mouseX(), mouseY = mouseY();
        if (moving != null) {
            moving.x = mouseX - grabX;
            moving.y = mouseY - grabY;
            moving.wantedX = squeeze > 0 ? moving.x / squeeze : moving.x;
            moving.wantedY = moving.y;
        }
        if (held != null) held.drag(mouseX, mouseY);

        Panel top = panelAt(mouseX, mouseY);
        for (Panel panel : panels) panel.draw(ui, panel == top ? mouseX : -1, panel == top ? mouseY : -1);
        boolean allowed = ServerWhitelist.isAllowed();
        String status = ClaudeClient.NAME + (ModuleManager.isPremium() ? " Premium" : "") + (allowed ? "" : ", paused on this server");
        ui.pill(status, screenWidth() - GAP, screenHeight() - GAP - 13, 1, allowed ? Theme.GOOD : Theme.BAD);
        ui.end();
    }

    @Override
    protected void mouseClicked(int ignoredX, int ignoredY, int button) {
        click(mouseX(), mouseY(), button);
    }

    void click(float mouseX, float mouseY, int button) {
        // The left button still has to be able to go somewhere else.
        if (button != 0 && focused != null && focused.press(Keys.ofMouse(button))) {
            focus(null);
            return;
        }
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

    /** The wheel scrolls the list under the mouse. */
    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        Panel panel = wheel == 0 ? null : panelAt(mouseX(), mouseY());
        if (panel != null) panel.scroll(-Math.signum(wheel) * WHEEL_STEP);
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
        return ui.screenWidth();
    }

    private float screenHeight() {
        return ui.screenHeight();
    }

    private float mouseX() {
        return Mouse.getX() / ui.scale;
    }

    private float mouseY() {
        return (mc.displayHeight - Mouse.getY() - 1) / ui.scale;
    }
}
