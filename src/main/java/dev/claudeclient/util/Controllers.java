package dev.claudeclient.util;

import net.java.games.input.Component;
import net.java.games.input.Controller;
import net.java.games.input.ControllerEnvironment;
import net.java.games.input.DirectInputEnvironmentPlugin;
import net.minecraft.util.Util;
import org.apache.logging.log4j.LogManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Reads steering wheels with pedals, joysticks and gamepads. That happens in a thread of its own, because looking for them
 * takes a while, and only once a key needs it.
 */
public final class Controllers {
    private static final Set<Integer> down = ConcurrentHashMap.newKeySet();
    private static final Queue<Integer> presses = new ConcurrentLinkedQueue<>();
    private static volatile Set<Integer> watched = Collections.emptySet();
    private static volatile boolean listening, search;
    private static volatile int heard;
    private static Thread thread;

    /** Only the thread uses these. */
    private static final List<Controller> devices = new ArrayList<>();
    private static final List<Pad> pads = new ArrayList<>();
    private static final List<Component[]> parts = new ArrayList<>();

    private Controllers() {}

    /** Tells which codes matter. Other keys in there do no harm. */
    public static void watch(Set<Integer> codes) {
        codes.removeIf(code -> !Pad.isCode(code));
        watched = codes;
        if (!codes.isEmpty()) start();
    }

    /** Looks for devices that were not there yet. */
    public static void search() {
        search = true;
    }

    /** Whether to wait for any press, to use it as a key. */
    public static void listen(boolean on) {
        heard = 0;
        if (on) search = true;
        listening = on;
        if (on) start();
    }

    /** The code of what was pressed while listening, or 0. */
    public static int heard() {
        return heard;
    }

    /** The next code that was pressed, or null. */
    public static Integer nextPress() {
        return presses.poll();
    }

    static boolean isDown(int code) {
        return down.contains(code);
    }

    private static synchronized void start() {
        if (thread != null) return;
        thread = new Thread(Controllers::run, "ClaudeClient controllers");
        thread.setDaemon(true);
        thread.start();
    }

    private static void run() {
        try {
            boolean listened = false;
            search = true;
            while (true) {
                boolean listen = listening;
                if (search && (listen || isMissing())) {
                    find();
                    listened = false;
                }
                search = false;
                read();
                if (listen) {
                    for (Pad pad : pads) {
                        if (!listened) pad.listen();
                        int code = pad.changed();
                        if (code != 0 && heard == 0 && listening) heard = code;
                    }
                }
                listened = listen;
                for (int code : watched) {
                    boolean now = false;
                    for (Pad pad : pads) now |= pad.id == Pad.idIn(code) && pad.isDown(code, down.contains(code));
                    if (!now) down.remove(code);
                    else if (down.add(code)) presses.add(code);
                }
                down.retainAll(watched);
                Thread.sleep(listen || !watched.isEmpty() ? 5 : 100);
            }
        } catch (InterruptedException e) {
            // Nothing does that.
        } catch (Throwable e) {
            // Without the native library of the game there are just no controllers.
            down.clear();
            LogManager.getLogger("ClaudeClient").warn("Controllers do not work", e);
        }
    }

    private static boolean isMissing() {
        for (int code : watched) if (pads.stream().noneMatch(pad -> pad.id == Pad.idIn(code))) return true;
        return false;
    }

    private static void find() {
        devices.clear();
        pads.clear();
        parts.clear();
        // The usual way on Windows also takes the raw mouse input, which other mods use.
        ControllerEnvironment all = Util.getOSType() == Util.EnumOS.WINDOWS ? new DirectInputEnvironmentPlugin() : ControllerEnvironment.getDefaultEnvironment();
        for (Controller device : all.getControllers()) {
            if (device.getType() == Controller.Type.MOUSE || device.getType() == Controller.Type.KEYBOARD) continue;
            List<Component> used = new ArrayList<>();
            for (Component part : device.getComponents()) if (kind(part) >= 0) used.add(part);
            // Keyboards and headsets show up as unknown devices that only have buttons.
            if (device.getType() == Controller.Type.UNKNOWN && used.stream().noneMatch(part -> kind(part) == Pad.AXIS)) continue;
            devices.add(device);
            parts.add(used.toArray(new Component[0]));
            pads.add(new Pad(device.getName(), used.stream().mapToInt(Controllers::kind).toArray()));
        }
    }

    private static int kind(Component part) {
        if (part.getIdentifier() == Component.Identifier.Axis.POV) return Pad.HAT;
        if (part.isRelative()) return -1;
        return part.isAnalog() ? Pad.AXIS : Pad.BUTTON;
    }

    private static void read() {
        for (int i = pads.size() - 1; i >= 0; i--) {
            if (!devices.get(i).poll()) {
                // Unplugged.
                devices.remove(i);
                parts.remove(i);
                pads.remove(i);
                continue;
            }
            Component[] own = parts.get(i);
            float[] values = new float[own.length];
            for (int part = 0; part < own.length; part++) values[part] = own[part].getPollData();
            pads.get(i).update(values);
        }
    }
}
