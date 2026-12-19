package com.arcanewands.item;

import com.arcanewands.magic.Spell;
import com.arcanewands.magic.SpellBook;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** A Spell Scroll. Read it (right-click) to learn its spell forever. The scroll is used up. */
public class SpellScrollItem extends Item {
    private final Spell spell;

    public SpellScrollItem(Spell spell, Item.Properties properties) {
        super(properties);
        this.spell = spell;
    }

    public Spell getSpell() {
        return spell;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (SpellBook.knows(player, spell)) {
            return InteractionResult.FAIL; // you already know this one
        }
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            if (SpellBook.learn(player, spell)) {
                stack.consume(1, player);
                server.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.2F);
                server.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.2, player.getZ(),
                        60, 0.5, 0.8, 0.5, 1.0);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.arcanewands.scroll.teaches", spell.displayName())
                .withStyle(s -> s.withColor(spell.color())));
        tooltip.accept(Component.translatable("spell.arcanewands." + spell.id() + ".desc").withStyle(s -> s.withColor(0xAAAAAA)));
        tooltip.accept(Component.translatable("tooltip.arcanewands.scroll.cost", spell.manaCost()).withStyle(s -> s.withColor(0x55FFFF)));
    }
}
