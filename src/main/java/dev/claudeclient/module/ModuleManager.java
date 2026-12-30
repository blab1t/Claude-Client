package dev.claudeclient.module;

import dev.claudeclient.module.impl.AimAssist;
import dev.claudeclient.module.impl.AntiBot;
import dev.claudeclient.module.impl.AutoClicker;
import dev.claudeclient.module.impl.BedAlarm;
import dev.claudeclient.module.impl.BedEsp;
import dev.claudeclient.module.impl.Blink;
import dev.claudeclient.module.impl.BridgeAssist;
import dev.claudeclient.module.impl.EnemyArrows;
import dev.claudeclient.module.impl.FastPlace;
import dev.claudeclient.module.impl.FastMine;
import dev.claudeclient.module.impl.Freelook;
import dev.claudeclient.module.impl.Fullbright;
import dev.claudeclient.module.impl.GhostHand;
import dev.claudeclient.module.impl.HitSelect;
import dev.claudeclient.module.impl.Hud;
import dev.claudeclient.module.impl.ItemEsp;
import dev.claudeclient.module.impl.KbDelay;
import dev.claudeclient.module.impl.KbDisplace;
import dev.claudeclient.module.impl.NoHitDelay;
import dev.claudeclient.module.impl.NoJumpDelay;
import dev.claudeclient.module.impl.NoHurtCam;
import dev.claudeclient.module.impl.PlayerEsp;
import dev.claudeclient.module.impl.ProjectileWarning;
import dev.claudeclient.module.impl.Sprint;
import dev.claudeclient.module.impl.SprintReset;
import dev.claudeclient.module.impl.StairJump;
import dev.claudeclient.module.impl.Trajectories;
import dev.claudeclient.module.impl.Timer;
import dev.claudeclient.module.impl.Velocity;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.TreeMap;

public final class ModuleManager {
    private static final String PREMIUM_LIST = "/META-INF/services/" + Module.class.getName();

    private final Map<String, Module> modules = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

    public ModuleManager() {
        // Public modules. Premium ones are listed in premium/src/main/resources/META-INF/services.
        register(new AimAssist());
        register(new AntiBot());
        register(new AutoClicker());
        register(new BedAlarm());
        register(new BedEsp());
        register(new Blink());
        register(new BridgeAssist());
        register(new EnemyArrows());
        register(new FastPlace());
        register(new FastMine());
        register(new Freelook());
        register(new Fullbright());
        register(new GhostHand());
        register(new HitSelect());
        register(new Hud());
        register(new ItemEsp());
        register(new KbDelay());
        register(new KbDisplace());
        register(new NoHitDelay());
        register(new NoJumpDelay());
        register(new NoHurtCam());
        register(new PlayerEsp());
        register(new ProjectileWarning());
        register(new Sprint());
        register(new SprintReset());
        register(new StairJump());
        register(new Trajectories());
        register(new Timer());
        register(new Velocity());
        for (Module module : ServiceLoader.load(Module.class, Module.class.getClassLoader())) register(module);
    }

    private void register(Module module) {
        if (modules.put(module.name, module) != null) {
            throw new IllegalStateException("Two modules are named " + module.name);
        }
    }

    public Collection<Module> all() {
        return Collections.unmodifiableCollection(modules.values());
    }

    public void refresh(boolean allowed) {
        for (Module module : modules.values()) module.refresh(allowed);
    }

    public static boolean isPremium() {
        return Module.class.getResource(PREMIUM_LIST) != null;
    }
}
