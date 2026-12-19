package com.arcanewands.magic;

import com.arcanewands.ArcaneWands;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Which spells a player knows and which one is selected.
 * Both live in attributes (like mana), so Minecraft saves them with the player
 * and sends them to the client for the HUD automatically.
 *   arcanewands:known_spells   - a bit for each spell you have learned
 *   arcanewands:selected_spell - the index of the spell the staff casts
 */
public final class SpellBook {
    private static Holder<Attribute> knownHolder;
    private static Holder<Attribute> selectedHolder;

    /** Server-side: the game time each player last cast each spell (for per-spell cooldowns). */
    private static final Map<Player, long[]> LAST_CAST = new WeakHashMap<>();

    private SpellBook() {}

    private static Holder<Attribute> known() {
        if (knownHolder == null) knownHolder = ArcaneWands.KNOWN_SPELLS.getHolder().orElseThrow();
        return knownHolder;
    }

    private static Holder<Attribute> selected() {
        if (selectedHolder == null) selectedHolder = ArcaneWands.SELECTED_SPELL.getHolder().orElseThrow();
        return selectedHolder;
    }

    public static Holder<Attribute> knownHolder() { return known(); }
    public static Holder<Attribute> selectedHolder() { return selected(); }

    private static int knownBits(Player player) {
        AttributeInstance a = player.getAttribute(known());
        return a == null ? 1 : (int) a.getBaseValue();
    }

    public static boolean knows(Player player, Spell spell) {
        if (player.getAbilities().instabuild) {
            return true; // creative mode: all spells unlocked
        }
        return (knownBits(player) & (1 << spell.ordinal())) != 0;
    }

    public static int knownCount(Player player) {
        if (player.getAbilities().instabuild) return Spell.values().length;
        return Integer.bitCount(knownBits(player));
    }

    /** Learns a spell. Returns false if the player already knew it. */
    public static boolean learn(Player player, Spell spell) {
        AttributeInstance a = player.getAttribute(known());
        if (a == null || (knownBits(player) & (1 << spell.ordinal())) != 0) return false;
        a.setBaseValue(knownBits(player) | (1 << spell.ordinal()));
        select(player, spell.ordinal());
        return true;
    }

    public static Spell getSelected(Player player) {
        AttributeInstance a = player.getAttribute(selected());
        Spell spell = Spell.byIndex(a == null ? 0 : (int) a.getBaseValue());
        return knows(player, spell) ? spell : Spell.FIREBALL;
    }

    /** Selects a spell, but only if the player knows it. */
    public static void select(Player player, int index) {
        Spell spell = Spell.byIndex(index);
        AttributeInstance a = player.getAttribute(selected());
        if (a != null && knows(player, spell)) {
            a.setBaseValue(spell.ordinal());
        }
    }

    /** The next (direction +1) or previous (-1) spell this player knows, after the current one. */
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
