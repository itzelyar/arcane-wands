package com.arcanewands.magic;

import com.arcanewands.ArcaneWands;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import com.arcanewands.item.ArcaneStaffItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Which spells a staff has and which one is selected.
 * Spells live ON THE STAFF (in its item data), not on the player:
 * put a Spell Scroll on an Arcane Staff in an anvil to add the spell.
 *   "Spells"   - a bit for each spell on the staff (a new staff has only Fireball)
 *   "Selected" - the index of the spell the staff casts
 * The Player-based methods look at the staff the player is holding.
 */
public final class SpellBook {
    private static Holder<Attribute> knownHolder;
    private static Holder<Attribute> selectedHolder;

    /** Server-side: the game time each player last cast each spell (for per-spell cooldowns). */
    private static final Map<Player, long[]> LAST_CAST = new WeakHashMap<>();

    private SpellBook() {}

    // The old attributes are still registered so old worlds load fine, but they aren't used anymore.
    public static Holder<Attribute> knownHolder() {
        if (knownHolder == null) knownHolder = ArcaneWands.KNOWN_SPELLS.getHolder().orElseThrow();
        return knownHolder;
    }

    public static Holder<Attribute> selectedHolder() {
        if (selectedHolder == null) selectedHolder = ArcaneWands.SELECTED_SPELL.getHolder().orElseThrow();
        return selectedHolder;
    }

    // ------------------------------------------------------------------ the staff's data

    /** The staff in the player's main hand, or else the off hand, or EMPTY. */
    public static ItemStack staff(Player player) {
        if (player.getMainHandItem().getItem() instanceof ArcaneStaffItem) return player.getMainHandItem();
        if (player.getOffhandItem().getItem() instanceof ArcaneStaffItem) return player.getOffhandItem();
        return ItemStack.EMPTY;
    }

    private static CompoundTag data(ItemStack staff) {
        return staff.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    public static int spellBits(ItemStack staff) {
        return data(staff).getIntOr("Spells", 1) | 1; // Fireball is always there
    }

    public static boolean has(ItemStack staff, Spell spell) {
        return (spellBits(staff) & (1 << spell.ordinal())) != 0;
    }

    /** Adds a spell to the staff (used by the anvil). */
    public static void addSpell(ItemStack staff, Spell spell) {
        int bits = spellBits(staff) | (1 << spell.ordinal());
        CustomData.update(DataComponents.CUSTOM_DATA, staff, tag -> {
            tag.putInt("Spells", bits);
            tag.putInt("Selected", spell.ordinal()); // the new spell is selected right away
        });
    }

    private static int selectedIndex(ItemStack staff) {
        return data(staff).getIntOr("Selected", 0);
    }

    // ------------------------------------------------------------------ player helpers (the held staff)

    public static boolean knows(Player player, Spell spell) {
        if (player.getAbilities().instabuild) {
            return true; // creative mode: all spells unlocked
        }
        ItemStack staff = staff(player);
        return staff.isEmpty() ? spell == Spell.FIREBALL : has(staff, spell);
    }

    public static int knownCount(Player player) {
        if (player.getAbilities().instabuild) return Spell.values().length;
        ItemStack staff = staff(player);
        return staff.isEmpty() ? 1 : Integer.bitCount(spellBits(staff));
    }

    public static Spell getSelected(Player player) {
        ItemStack staff = staff(player);
        Spell spell = Spell.byIndex(staff.isEmpty() ? 0 : selectedIndex(staff));
        return knows(player, spell) ? spell : Spell.FIREBALL;
    }

    /** Selects a spell on the held staff, but only if the staff has it. */
    public static void select(Player player, int index) {
        Spell spell = Spell.byIndex(index);
        ItemStack staff = staff(player);
        if (!staff.isEmpty() && knows(player, spell)) {
            CustomData.update(DataComponents.CUSTOM_DATA, staff, tag -> tag.putInt("Selected", spell.ordinal()));
        }
    }

    /** The next (direction +1) or previous (-1) spell on the held staff, after the current one. */
    public static int nextKnown(Player player, int direction) {
        int count = Spell.values().length;
        int current = getSelected(player).ordinal();
        for (int step = 1; step <= count; step++) {
            int index = Math.floorMod(current + direction * step, count);
            if (knows(player, Spell.byIndex(index))) return index;
        }
        return current;
    }

    /** Ticks left before this spell can be cast again (0 = ready). */
    public static long cooldownLeft(Player player, Spell spell, long gameTime) {
        long[] times = LAST_CAST.get(player);
        if (times == null) return 0;
        return Math.max(0, times[spell.ordinal()] + spell.cooldown() - gameTime);
    }

    public static void markCast(Player player, Spell spell, long gameTime) {
        LAST_CAST.computeIfAbsent(player, p -> {
            long[] t = new long[Spell.values().length];
            java.util.Arrays.fill(t, Long.MIN_VALUE / 2);
            return t;
        })[spell.ordinal()] = gameTime;
    }
}
