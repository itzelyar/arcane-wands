package com.arcanewands.client;

import com.arcanewands.ArcaneWands;
import com.arcanewands.item.ArcaneStaffItem;
import com.arcanewands.magic.Mana;
import com.arcanewands.magic.Spell;
import com.arcanewands.magic.SpellBook;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.gui.overlay.ForgeLayeredDraw;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * The staff HUD, one column on the left side of the screen:
 *  - the vertical spell bar (while holding the staff)
 *  - right under it, the vertical blue mana bar with the number next to it
 *    (also shown while holding a mana shard or while mana refills)
 *  - when you switch spells, the new spell's name also pops up above the hotbar for a moment
 */
@Mod.EventBusSubscriber(modid = ArcaneWands.MODID, value = Dist.CLIENT)
public final class ManaHud {
    private static final int MANA_WIDTH = 6;
    private static final int MANA_HEIGHT = 40;
    private static final long FLASH_MILLIS = 1500;

    private static long flashUntil;
    private static int flashSpell;
    private static long hintUntil;

    /** Shown when you Ctrl+scroll but only know one spell. */
    static void flashHint() {
        hintUntil = System.currentTimeMillis() + 2500;
    }

    private ManaHud() {}

    /** Called when the player switches spells; shows the name big for a moment (before the server confirms it). */
    static void flashSpellName(int spellIndex) {
        flashSpell = spellIndex;
        flashUntil = System.currentTimeMillis() + FLASH_MILLIS;
    }

    @SubscribeEvent
    public static void onAddLayers(AddGuiOverlayLayersEvent event) {
        SpellScroller.register(); // backup: make sure Ctrl + scroll is hooked even if client setup didn't do it
        event.getLayeredDraw().add(ForgeLayeredDraw.PRE_SLEEP_STACK, ArcaneWands.id("mana_bar"), ManaHud::extract);
    }

    private static void extract(GuiGraphicsExtractor gg, DeltaTracker deltaTracker) {
        try {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (player == null || player.isSpectator()) {
                return;
            }
            double mana = Mana.get(player);
            boolean holdingStaff = player.getMainHandItem().getItem() instanceof ArcaneStaffItem
                    || player.getOffhandItem().getItem() instanceof ArcaneStaffItem;
            boolean holdingMagic = holdingStaff || isShard(player.getMainHandItem().getItem()) || isShard(player.getOffhandItem().getItem());
            if (!holdingMagic && mana >= Mana.MAX) {
                return;
            }

            int screenW = mc.getWindow().getGuiScaledWidth();
            int screenH = mc.getWindow().getGuiScaledHeight();

            // Everything sits in one column on the left side, centred vertically:
            //   [spell bar, vertical]   (only while holding the staff)
            //   [mana bar, vertical] 72
            List<Spell> shown = knownSpells(player);
            int spellBarHeight = holdingStaff ? Math.round((SLOT * shown.size() + 4) * BAR_SCALE) : 0;
            int columnWidth = Math.round((SLOT + 4) * BAR_SCALE);
            int totalHeight = spellBarHeight + 4 + MANA_HEIGHT;
            int left = 4;
            int top = (screenH - totalHeight) / 2;
            if (holdingStaff) {
                drawSpellBar(gg, player, shown, left, top, mana);
            }

            // mana bar: frame, dark inside, blue fill from the bottom up, centred under the spell bar
            int x0 = left + columnWidth / 2 - MANA_WIDTH / 2;
            int x1 = x0 + MANA_WIDTH;
            int y0 = top + (holdingStaff ? spellBarHeight + 4 : 0);
            int y1 = y0 + MANA_HEIGHT;
            gg.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, 0xFF14143A);
            gg.fill(x0, y0, x1, y1, 0xB0000000);
            int filled = (int) Math.round(MANA_HEIGHT * Math.max(0.0, Math.min(1.0, mana / Mana.MAX)));
            if (filled > 0) {
                gg.fill(x0, y1 - filled, x1, y1, 0xFF2F6BFF);
                gg.fill(x0, y1 - filled, x0 + 2, y1, 0xFF7FB2FF); // shine on the left edge
            }
            // mana number next to the bar
            String number = String.valueOf((int) mana);
            gg.text(mc.font, Component.literal(number), x1 + 3, y1 - 8, 0xFF8FC4FF, true);

            if (holdingStaff && System.currentTimeMillis() < hintUntil) {
                Component hint = Component.translatable("hud.arcanewands.need_scrolls");
                gg.text(mc.font, hint, screenW / 2 - mc.font.width(hint) / 2, screenH - 72, 0xFFFFD27F, true);
            }

            // when you switch spells, the new spell's name pops up above the hotbar for a moment
            if (holdingStaff && System.currentTimeMillis() < flashUntil) {
                Component name = Spell.byIndex(flashSpell).displayName();
                gg.text(mc.font, name, screenW / 2 - mc.font.width(name) / 2, screenH - 72,
                        0xFF000000 | Spell.byIndex(flashSpell).color(), true);
            }
        } catch (RuntimeException e) {
            // Never crash the game because of the HUD; just skip drawing this frame
        }
    }

    // ------------------------------------------------------------------ spell bar

    private static final float BAR_SCALE = 0.75F; // smaller than the normal hotbar
    private static final int SLOT = 20;            // slot size before scaling
    private static Identifier[] icons;             // the spell icon textures (textures/gui/spell/<spell>.png)

    /**
     * A second, smaller hotbar for spells: a vertical column on the left side of the screen.
     * Only spells you have learned are shown. Selected = bright frame in the spell's color. Not enough mana = red tint.
     */
    /** The spells this player has learned, in order. Spells you don't know aren't shown at all. */
    private static List<Spell> knownSpells(LocalPlayer player) {
        List<Spell> list = new ArrayList<>();
        for (Spell spell : Spell.values()) {
            if (SpellBook.knows(player, spell)) list.add(spell);
        }
        return list;
    }

    private static void drawSpellBar(GuiGraphicsExtractor gg, LocalPlayer player, List<Spell> shown, int left, int top, double mana) {
        Spell[] spells = Spell.values();
        if (icons == null) {
            icons = new Identifier[spells.length];
            for (Spell spell : spells) {
                icons[spell.ordinal()] = ArcaneWands.id("textures/gui/spell/" + spell.id() + ".png");
            }
        }
        Spell selected = System.currentTimeMillis() < flashUntil ? Spell.byIndex(flashSpell) : SpellBook.getSelected(player);
        int barHeight = SLOT * shown.size();

        gg.pose().pushMatrix();
        gg.pose().translate(left + 2 * BAR_SCALE, top + 2 * BAR_SCALE);
        gg.pose().scale(BAR_SCALE, BAR_SCALE);
        try {
            // dark blue panel
            gg.fill(-2, -2, SLOT + 2, barHeight + 2, 0xFF14143A);
            gg.fill(-1, -1, SLOT + 1, barHeight + 1, 0xA0000000);
            for (int i = 0; i < shown.size(); i++) {
                Spell spell = shown.get(i);
                int y = i * SLOT;
                gg.fill(1, y + 1, SLOT - 1, y + SLOT - 1, 0x60303060);       // slot
                if (spell == selected) {                                     // frame in the spell's color
                    int c = 0xFF000000 | spell.color();
                    gg.fill(-1, y - 1, SLOT + 1, y + 1, c);
                    gg.fill(-1, y + SLOT - 1, SLOT + 1, y + SLOT + 1, c);
                    gg.fill(-1, y - 1, 1, y + SLOT + 1, c);
                    gg.fill(SLOT - 1, y - 1, SLOT + 1, y + SLOT + 1, c);
                }
                gg.blit(RenderPipelines.GUI_TEXTURED, icons[spell.ordinal()], 2, y + 2, 0.0F, 0.0F, 16, 16, 16, 16);
                if (mana < spell.manaCost() && !player.getAbilities().instabuild) {
                    gg.fill(1, y + 1, SLOT - 1, y + SLOT - 1, 0x70FF2020);   // not enough mana: red
                }
            }
        } finally {
            gg.pose().popMatrix(); // always undo the shrinking, even if something failed
        }
    }

    private static boolean isShard(Item item) {
        return item == ArcaneWands.MANA_SHARD.get() || item == ArcaneWands.MANA_POTION.get();
    }
}
