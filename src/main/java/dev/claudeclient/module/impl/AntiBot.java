package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.Players;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** Filters NPCs and newly joined player entities from modules that target or display players. */
public final class AntiBot extends Module {
    private static AntiBot instance;

    private final BooleanSetting hideNpcs = add(new BooleanSetting("Hide NPCs", true),
            "Ignores players missing from the tab list, such as shopkeepers.");
    private final NumberSetting spawnGrace = add(new NumberSetting("Spawn grace (seconds)", 0, 0, 10, 0.5),
            "Ignores players this long after they appear, which is when anticheats spawn fake ones.");
    private final Map<UUID, Long> joinedAt = new HashMap<>();

    public AntiBot() {
        super("AntiBot", Category.OTHER, "Filters NPCs and newly spawned players from player modules.");
        instance = this;
    }

    /** Shared filter used by ESP and player-targeting modules. */
    public static boolean shouldIgnore(EntityPlayer player) {
        AntiBot filter = instance;
        if (filter == null || !filter.isActive() || player == null) return false;
        if (filter.hideNpcs.get() && Players.isNpc(player)) return true;
        Long joined = filter.joinedAt.get(player.getUniqueID());
        return joined != null && System.currentTimeMillis() - joined < filter.spawnGrace.get() * 1000;
    }

    @SubscribeEvent
    public void onEntityJoin(EntityJoinWorldEvent event) {
        if (!event.world.isRemote || !(event.entity instanceof EntityPlayer) || event.entity == mc.thePlayer) return;
        joinedAt.put(event.entity.getUniqueID(), System.currentTimeMillis());
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || joinedAt.isEmpty()) return;
        long cutoff = System.currentTimeMillis() - 10_000;
        Iterator<Long> times = joinedAt.values().iterator();
        while (times.hasNext()) if (times.next() < cutoff) times.remove();
    }

    @Override
    protected void onDisable() {
        joinedAt.clear();
    }
}
