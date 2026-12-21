package com.arcanewands.magic;

import com.arcanewands.item.ArcaneStaffItem;
import com.arcanewands.item.SpellScrollItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.AnvilUpdateEvent;

/** Anvil: Arcane Staff (left) + Spell Scroll (right) = the staff with that spell added. Costs 5 levels. */
public final class AnvilSpells {
    public static final int LEVEL_COST = 5;

    private AnvilSpells() {}

    public static void register() {
        AnvilUpdateEvent.BUS.addListener(AnvilSpells::onAnvil);
    }

    private static void onAnvil(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        if (!(left.getItem() instanceof ArcaneStaffItem) || !(right.getItem() instanceof SpellScrollItem scroll)) return;
        Spell spell = scroll.getSpell();
        if (SpellBook.has(left, spell)) return; // the staff already has this spell: no result
        ItemStack out = left.copy();
        SpellBook.addSpell(out, spell);
        String name = event.getName();
        if (name != null && !name.isBlank() && !name.equals(left.getHoverName().getString())) {
            out.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        }
        event.setOutput(out);
        event.setCost(LEVEL_COST);
        event.setMaterialCost(1); // uses one scroll
    }
}
