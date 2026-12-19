package com.arcanewands.client;

import com.arcanewands.ArcaneWands;
import com.arcanewands.item.ArcaneStaffItem;
import com.arcanewands.magic.SpellBook;
import com.arcanewands.network.Network;
import com.arcanewands.network.SelectSpellPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.function.Predicate;

/**
 * Hold the Arcane Staff, hold Ctrl and scroll the mouse wheel: switches to the next/previous spell
 * you know. The scroll is "eaten", so your hotbar slot doesn't change while you do it.
 */
@Mod.EventBusSubscriber(modid = ArcaneWands.MODID, value = Dist.CLIENT)
public final class SpellScroller {
    private SpellScroller() {}

    private static boolean registered;

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        register();
    }

    /** Hooks the mouse wheel. Called from more than one startup event; only the first call does anything. */
    static synchronized void register() {
        if (!registered) {
            registered = true;
            InputEvent.MouseScrollingEvent.BUS.addListener((Predicate<InputEvent.MouseScrollingEvent>) SpellScroller::onScroll);
            ArcaneWands.LOGGER.info("Arcane Wands: Ctrl + mouse wheel spell switching is active");
        }
    }

    /** Returns true to cancel the normal scroll (hotbar change). */
    private static boolean onScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !(player.getMainHandItem().getItem() instanceof ArcaneStaffItem) || !mc.hasControlDown()) {
            return false;
        }
        double delta = event.getDeltaY();
        if (delta == 0) {
            return false;
        }
        int direction = delta < 0 ? 1 : -1; // scroll down = next spell
        int next = SpellBook.nextKnown(player, direction);
        if (next != SpellBook.getSelected(player).ordinal()) {
            Network.sendToServer(new SelectSpellPacket(next));
            player.playSound(SoundEvents.BOOK_PAGE_TURN, 0.6F, 1.4F);
            ManaHud.flashSpellName(next);
        } else {
            ManaHud.flashHint(); // only one spell known: tell the player how to get more
        }
        return true;
    }
}
