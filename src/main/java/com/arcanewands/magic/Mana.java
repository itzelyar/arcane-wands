package com.arcanewands.magic;

import com.arcanewands.ArcaneWands;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;

/** Reading and changing a player's mana. Mana lives in the arcanewands:mana attribute. */
public final class Mana {
    public static final double MAX = 100.0;
    public static final double REGEN_PER_SECOND = 2.0;

    private static Holder<Attribute> holder;

    private Mana() {}

    public static Holder<Attribute> holder() {
        if (holder == null) {
            holder = ArcaneWands.MANA.getHolder().orElseThrow();
        }
        return holder;
    }

    public static double get(Player player) {
        AttributeInstance instance = player.getAttribute(holder());
        return instance == null ? 0.0 : instance.getBaseValue();
    }

    public static void set(Player player, double value) {
        AttributeInstance instance = player.getAttribute(holder());
        if (instance != null) {
            double clamped = Math.max(0.0, Math.min(MAX, value));
            if (instance.getBaseValue() != clamped) {
                instance.setBaseValue(clamped);
            }
        }
    }

    public static void add(Player player, double amount) {
        set(player, get(player) + amount);
    }

    /** Creative players have unlimited mana. */
    public static boolean has(Player player, int cost) {
        return player.getAbilities().instabuild || get(player) >= cost;
    }

    public static void spend(Player player, int cost) {
        if (!player.getAbilities().instabuild) {
            add(player, -cost);
        }
    }
}
