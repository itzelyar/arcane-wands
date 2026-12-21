package com.arcanewands.item;

import com.arcanewands.magic.Mana;
import com.arcanewands.magic.Spell;
import com.arcanewands.magic.SpellBook;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * The Arcane Staff. Right-click casts the selected spell.
 * Hold Ctrl and scroll the mouse wheel to switch spells (see client/SpellScroller).
 * It has 300 durability: each cast uses 1. Spells are added with Spell Scrolls in an anvil.
 */
public class ArcaneStaffItem extends Item {
    /** Short pause between any two casts, so the staff can't be spammed. */
    private static final int GLOBAL_COOLDOWN = 10;

    public ArcaneStaffItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Spell spell = SpellBook.getSelected(player);

        if (!Mana.has(player, spell.manaCost())) {
            fizzle(level, player);
            return InteractionResult.FAIL;
        }
        if (level instanceof ServerLevel server) {
            if (SpellBook.cooldownLeft(player, spell, server.getGameTime()) > 0) {
                fizzle(level, player); // this spell is still recharging
                return InteractionResult.FAIL;
            }
            if (spell.cast(server, player)) {
                Mana.spend(player, spell.manaCost());
                SpellBook.markCast(player, spell, server.getGameTime());
                player.getCooldowns().addCooldown(stack, Math.min(spell.cooldown(), GLOBAL_COOLDOWN));
                // every spell wears the staff down a little (300 casts). Repair it with Amethyst Shards in an anvil.
                stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static void fizzle(Level level, Player player) {
        if (level instanceof ServerLevel server) {
            server.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.5F, 1.6F);
            server.sendParticles(ParticleTypes.SMOKE, player.getX(), player.getEyeY() - 0.3, player.getZ(),
                    6, 0.2, 0.2, 0.2, 0.01);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.arcanewands.staff.cast").withStyle(s -> s.withColor(0xAAAAAA)));
        tooltip.accept(Component.translatable("tooltip.arcanewands.staff.switch").withStyle(s -> s.withColor(0x55FFFF)));
        tooltip.accept(Component.translatable("tooltip.arcanewands.staff.spells").withStyle(s -> s.withColor(0xFFD27F)));
        for (Spell spell : Spell.values()) {
            if (SpellBook.has(stack, spell)) {
                tooltip.accept(Component.literal("  ").append(spell.displayName()).withStyle(s -> s.withColor(spell.color())));
            }
        }
        tooltip.accept(Component.translatable("tooltip.arcanewands.staff.scrolls").withStyle(s -> s.withColor(0xAAAAAA)));
    }
}
