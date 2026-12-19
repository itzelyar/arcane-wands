package com.arcanewands.item;

import com.arcanewands.magic.Mana;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Mana Shard (+40 mana) and Mana Potion (mana back to full).
 * Right-click to use it instantly.
 */
public class ManaShardItem extends Item {
    private final double mana;

    public ManaShardItem(Item.Properties properties, double mana) {
        super(properties);
        this.mana = mana;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (Mana.get(player) >= Mana.MAX) {
            return InteractionResult.PASS; // already full
        }
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            Mana.add(player, mana); // never goes above the maximum
            stack.consume(1, player);
            server.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 1.0F, 1.4F);
            server.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.0, player.getZ(),
                    20, 0.4, 0.6, 0.4, 0.5);
        }
        return InteractionResult.SUCCESS;
    }
}
