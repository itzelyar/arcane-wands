package com.arcanewands.item;

import com.arcanewands.magic.Spell;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** A Spell Scroll. Put it on an Arcane Staff in an anvil to add its spell to that staff. */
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
        // Scrolls don't work on you: they go on an Arcane Staff, in an anvil.
        if (level.isClientSide()) {
            player.sendOverlayMessage(Component.translatable("message.arcanewands.scroll_use_anvil"));
        }
        return InteractionResult.FAIL;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.arcanewands.scroll.teaches", spell.displayName())
                .withStyle(s -> s.withColor(spell.color())));
        tooltip.accept(Component.translatable("spell.arcanewands." + spell.id() + ".desc").withStyle(s -> s.withColor(0xAAAAAA)));
        tooltip.accept(Component.translatable("tooltip.arcanewands.scroll.cost", spell.manaCost()).withStyle(s -> s.withColor(0x55FFFF)));
        tooltip.accept(Component.translatable("tooltip.arcanewands.scroll.how").withStyle(s -> s.withColor(0xFFD27F)));
    }
}
