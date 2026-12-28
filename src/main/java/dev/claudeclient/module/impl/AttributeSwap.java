package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.ModeSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.Input;
import dev.claudeclient.util.Players;
import dev.claudeclient.util.SneakTiming;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Random;

/**
 * The server works out the damage of the item in someone's hand once per tick, when they move. Enchantments get looked
 * up in the moment of the hit. So whoever changes from a sword to a Knockback stick and hits within the same tick gets
 * the damage of the sword and the knockback of the stick.
 *
 * <p>It takes a tick until the sword counts again, and hits in between would be weak ones. They are left out.
 */
public final class AttributeSwap extends Module {
    private static AttributeSwap instance;

    private final ModeSetting swapTo = add(new ModeSetting("Swap to", "Knockback", "Knockback", "Fire aspect", "Slot"),
            "Hits with the best Knockback or Fire Aspect item of your hotbar and keeps the damage of your sword. Slot always takes the same slot.");
    private final NumberSetting slot = add(new NumberSetting("Slot", 2, 1, 9, 1),
            "Which slot the Slot mode takes.");
    private final NumberSetting chance = add(new NumberSetting("Chance %", 70, 5, 100, 5),
            "How many of your hits get swapped. Wanders a little, because everyone has good and bad moments.");
    private final NumberSetting minBack = add(new NumberSetting("Min swap back (ms)", 50, 50, 500, 5),
            "The shortest it keeps the other item in your hand. You do not hit in that time.");
    private final NumberSetting maxBack = add(new NumberSetting("Max swap back (ms)", 170, 50, 500, 5),
            "The longest it normally keeps the other item in your hand.");
    private final NumberSetting slowChance = add(new NumberSetting("Slow swap back %", 8, 0, 50, 1),
            "How often it swaps back too late, like people do.");
    private final NumberSetting slowBy = add(new NumberSetting("Slow by (ms)", 120, 10, 400, 10),
            "How much too late that is at most.");
    private final NumberSetting mistimed = add(new NumberSetting("Mistimed %", 8, 0, 50, 1),
            "How often it swaps a tick too early or too late. Early costs the damage, late the knockback. Nobody times all of them.");
    private final NumberSetting pause = add(new NumberSetting("Pause (ms)", 400, 0, 5000, 50),
            "About how long it waits after a swap before the next one. Different every time.");
    private final BooleanSetting mobs = add(new BooleanSetting("Also mobs", true),
            "Swaps for zombies and other mobs too, not only for players.");

    private final Random random = new Random();
    private final SneakTiming timing = new SneakTiming(random);
    /** The slot of the sword while something else is in the hand, or -1, and the slot of that. */
    private int home = -1, out;
    private int backIn, pauseLeft;
    /** Whether the sword came back in this tick. The server only counts it from the next one on. */
    private boolean settling;
    /** Whether the swap came too early and the click follows now. */
    private boolean clickLeft;
    /** The slot of a swap that comes too late, or -1. */
    private int late = -1;
    /** Decided once per hit, so that a low chance is not rolled again with every click. */
    private EntityLivingBase decidedFor;
    private boolean use;
    private double form;

    public AttributeSwap() {
        super("Attribute Swap", Category.COMBAT, "Hits with your knockback stick, but with the damage of your sword.");
        instance = this;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onTickStart(TickEvent.ClientTickEvent event) {
        // KB Displace decides at the same time which clicks happen in this tick, so it calls this when it is done.
        if (event.phase == TickEvent.Phase.START && !KbDisplace.isOn()) swap();
    }

    /** Has to come after everything else that adds clicks or holds them back. */
    static void afterClicks() {
        if (instance.isActive()) instance.swap();
    }

    private void swap() {
        if (mc.thePlayer == null) return;
        InventoryPlayer items = mc.thePlayer.inventory;
        KeyBinding attack = mc.gameSettings.keyBindAttack;
        settling = false;
        pauseLeft = Math.max(0, pauseLeft - 1);
        if (home >= 0) {
            takeClicks(attack);
            if (clickLeft && mc.currentScreen == null) KeyBinding.onTick(attack.getKeyCode());
            clickLeft = false;
            // Whoever picks another item themself wants to keep it.
            if (items.currentItem != out) home = -1;
            else if (--backIn <= 0) putBack();
            return;
        }
        if (late >= 0) {
            takeClicks(attack);
            if (items.currentItem != late) take(late);
            late = -1;
            return;
        }
        if (mc.currentScreen != null || !Input.isQueued(attack)) return;
        // Silent turns have changed what this click hits.
        mc.entityRenderer.getMouseOver(1);
        if (holdsClickBack()) takeClicks(attack);
    }

    /** A real click arrives in the middle of the tick, after the handler above. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onMouse(MouseEvent event) {
        KeyBinding attack = mc.gameSettings.keyBindAttack;
        if (!event.buttonstate || event.button - 100 != attack.getKeyCode() || mc.currentScreen != null) return;
        if (home < 0 && !settling && !holdsClickBack()) return;
        event.setCanceled(true);
        KeyBinding.setKeyBindState(attack.getKeyCode(), true);
    }

    private static void takeClicks(KeyBinding key) {
        while (key.isPressed()) ;
    }

    /** Swaps for the click that comes now, if it should. Returns whether that click has to wait for the next tick. */
    private boolean holdsClickBack() {
        int found = plan();
        if (found < 0) return false;
        double roll = random.nextDouble() * 100;
        if (roll < mistimed.get() / 2) {
            take(found);
            backIn++;
            return clickLeft = true;
        }
        if (roll < mistimed.get()) late = found;
        else take(found);
        return false;
    }

    /** The slot to hit with, or -1 to leave this hit alone. */
    private int plan() {
        ItemStack held = mc.thePlayer.getHeldItem();
        if (held == null || !(held.getItem() instanceof ItemSword || held.getItem() instanceof ItemAxe)) return -1;
        Entity entity = mc.objectMouseOver == null ? null : mc.objectMouseOver.entityHit;
        if (!Players.isTarget(entity, mobs.get()) || mc.thePlayer.isUsingItem()) return -1;
        EntityLivingBase target = (EntityLivingBase) entity;
        // Only hits after the flashing count. With a high ping it ends a bit earlier on the server.
        if (target.hurtTime > KbDisplace.pingTicks()) {
            decidedFor = null;
            return -1;
        }
        if (decidedFor != target) {
            decidedFor = target;
            form = form * 0.9 + random.nextGaussian() * 4;
            use = pauseLeft == 0 && random.nextDouble() * 100 < chance.get() + (chance.get() < 100 ? form : 0);
        }
        return use ? find(held) : -1;
    }

    private int find(ItemStack held) {
        InventoryPlayer items = mc.thePlayer.inventory;
        if (swapTo.is("Slot")) {
            int wanted = (int) Math.round(slot.get()) - 1;
            return wanted == items.currentItem || items.mainInventory[wanted] == null ? -1 : wanted;
        }
        int enchantment = (swapTo.is("Knockback") ? Enchantment.knockback : Enchantment.fireAspect).effectId;
        int found = -1, best = EnchantmentHelper.getEnchantmentLevel(enchantment, held);
        for (int i = 0; i < InventoryPlayer.getHotbarSize(); i++) {
            int level = EnchantmentHelper.getEnchantmentLevel(enchantment, items.mainInventory[i]);
            if (level <= best) continue;
            best = level;
            found = i;
        }
        return found;
    }

    /** The game tells the server about the new item right before the hit. */
    private void take(int found) {
        InventoryPlayer items = mc.thePlayer.inventory;
        home = items.currentItem;
        items.currentItem = out = found;
        backIn = Math.max(1, timing.next(minBack.get(), maxBack.get(), slowChance.get(), 10, slowBy.get()));
        pauseLeft = (int) Math.round(pause.get() / 50 * (0.6 + 0.8 * random.nextDouble()));
        decidedFor = null;
    }

    private void putBack() {
        mc.thePlayer.inventory.currentItem = home;
        home = -1;
        settling = true;
    }

    @Override
    protected void onDisable() {
        if (home >= 0 && mc.thePlayer != null && mc.thePlayer.inventory.currentItem == out) putBack();
        home = late = -1;
        pauseLeft = 0;
        clickLeft = settling = false;
        decidedFor = null;
    }
}
