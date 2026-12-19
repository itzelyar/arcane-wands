package com.arcanewands.magic;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

/** Every spell the Arcane Staff can cast. Fireball is known from the start; the rest come from Spell Scrolls. */
public enum Spell {
    //         id           mana  cooldown(ticks)  color      what it does
    FIREBALL(  "fireball",   15,   10,            0xFF7A33, Spells::fireball),
    FROST(     "frost",      20,   20,            0x8FE6FF, Spells::frostCone),
    WIND(      "wind",       15,   20,            0xBFF5E8, Spells::windDash),
    HEALING(   "healing",    30,   60,            0xFF7FB0, Spells::heal),
    BLINK(     "blink",      20,   20,            0xB27CFF, Spells::blink),
    GUARDIAN(  "guardian",   40,   200,           0xD0DCFF, Spells::guardian),
    LIGHTNING( "lightning",  35,   40,            0xFFF06A, Spells::lightning);

    @FunctionalInterface
    public interface Effect {
        /** Returns true if the spell was cast (no target = no mana spent). */
        boolean cast(ServerLevel level, Player player);
    }

    private final String id;
    private final int manaCost;
    private final int cooldown;
    private final int color;
    private final Effect effect;

    Spell(String id, int manaCost, int cooldown, int color, Effect effect) {
        this.id = id;
        this.manaCost = manaCost;
        this.cooldown = cooldown;
        this.color = color;
        this.effect = effect;
    }

    public String id() { return id; }
    public int manaCost() { return manaCost; }
    public int cooldown() { return cooldown; }
    public int color() { return color; }
    public boolean cast(ServerLevel level, Player player) { return effect.cast(level, player); }

    public Component displayName() {
        return Component.translatable("spell.arcanewands." + id);
    }

    public static Spell byIndex(int index) {
        Spell[] all = values();
        return all[Math.floorMod(index, all.length)];
    }
}
