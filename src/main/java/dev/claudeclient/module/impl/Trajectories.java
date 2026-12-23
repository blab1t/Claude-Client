package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.util.Ballistics;
import dev.claudeclient.util.Draw3D;
import dev.claudeclient.util.Players;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemFireball;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class Trajectories extends Module {
    private final BooleanSetting fireballs = add(new BooleanSetting("Fireballs", true),
            "Also shows the path while you hold a fireball.");
    private final BooleanSetting others = add(new BooleanSetting("Other players' aim", false),
            "Shows where enemies would shoot too.");
    private final LandingColors colors = new LandingColors(this::add);

    public Trajectories() {
        super("Trajectories", Category.RENDER, "Shows where your bow, pearl or fireball will go.");
    }

    @SubscribeEvent
    public void onRender(RenderWorldLastEvent event) {
        Draw3D.begin();
        for (EntityPlayer player : mc.theWorld.playerEntities) {
            if (player != mc.thePlayer && (!others.get() || !Players.isEnemy(player))) continue;
            if (player.getHeldItem() != null && player.getHeldItem().getItem() instanceof ItemFireball && !fireballs.get()) continue;
            Ballistics.Shot shot = Ballistics.held(player, event.partialTicks);
            if (shot == null) continue;
            Ballistics.Path path = Ballistics.trace(mc.theWorld, shot, 0);
            LandingColors.draw(path, colors.of(path), event.partialTicks);
        }
        Draw3D.end();
    }
}
