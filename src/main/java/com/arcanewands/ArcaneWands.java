package com.arcanewands;

import com.arcanewands.item.ArcaneStaffItem;
import com.arcanewands.item.ManaShardItem;
import com.arcanewands.item.SpellScrollItem;
import com.arcanewands.magic.Mana;
import com.arcanewands.magic.Spell;
import com.arcanewands.magic.SpellBook;
import com.arcanewands.network.Network;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;

@Mod(ArcaneWands.MODID)
public final class ArcaneWands {
    public static final String MODID = "arcanewands";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(Registries.ATTRIBUTE, MODID);

    // Player data stored as attributes: Minecraft saves them and sends them to the client for us.
    public static final RegistryObject<Attribute> MANA = ATTRIBUTES.register("mana",
            () -> new RangedAttribute("attribute.name.arcanewands.mana", Mana.MAX, 0.0, 1000.0).setSyncable(true));
    /** One bit per spell. Default 1 = only Fireball is known. */
    public static final RegistryObject<Attribute> KNOWN_SPELLS = ATTRIBUTES.register("known_spells",
            () -> new RangedAttribute("attribute.name.arcanewands.known_spells", 1.0, 0.0, 1023.0).setSyncable(true));
    public static final RegistryObject<Attribute> SELECTED_SPELL = ATTRIBUTES.register("selected_spell",
            () -> new RangedAttribute("attribute.name.arcanewands.selected_spell", 0.0, 0.0, 31.0).setSyncable(true));

    // ---- Items ----
    public static final RegistryObject<Item> ARCANE_STAFF = ITEMS.register("arcane_staff",
            () -> new ArcaneStaffItem(new Item.Properties().setId(ITEMS.key("arcane_staff")).durability(300).repairable(Items.AMETHYST_SHARD).rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> MANA_SHARD = ITEMS.register("mana_shard",
            () -> new ManaShardItem(new Item.Properties().setId(ITEMS.key("mana_shard")).stacksTo(16).rarity(Rarity.UNCOMMON), 40));
    /** Mana Potion: fills your mana all the way back to 100. */
    public static final RegistryObject<Item> MANA_POTION = ITEMS.register("mana_potion",
            () -> new ManaShardItem(new Item.Properties().setId(ITEMS.key("mana_potion")).stacksTo(16).rarity(Rarity.RARE), Mana.MAX));

    /** A Spell Scroll for every spell except Fireball (which everyone knows from the start). */
    public static final List<RegistryObject<Item>> SCROLLS = new ArrayList<>();
    static {
        for (Spell spell : Spell.values()) {
            if (spell == Spell.FIREBALL) continue;
            String name = spell.id() + "_scroll";
            Rarity rarity = spell == Spell.LIGHTNING || spell == Spell.GUARDIAN || spell == Spell.BLINK ? Rarity.RARE : Rarity.UNCOMMON;
            SCROLLS.add(ITEMS.register(name, () -> new SpellScrollItem(spell,
                    new Item.Properties().setId(ITEMS.key(name)).stacksTo(16).rarity(rarity))));
        }
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }

    public ArcaneWands(FMLJavaModLoadingContext context) {
        var modBusGroup = context.getModBusGroup();
        ITEMS.register(modBusGroup);
        ATTRIBUTES.register(modBusGroup);

        FMLCommonSetupEvent.getBus(modBusGroup).addListener(event -> Network.init());
        EntityAttributeModificationEvent.BUS.addListener(ArcaneWands::addAttributesToPlayers);
        TickEvent.PlayerTickEvent.Post.BUS.addListener(ArcaneWands::onPlayerTick);
        BuildCreativeModeTabContentsEvent.BUS.addListener(ArcaneWands::addCreative);
        com.arcanewands.magic.AnvilSpells.register();
    }

    private static void addAttributesToPlayers(EntityAttributeModificationEvent event) {
        event.add(EntityTypes.PLAYER, Mana.holder());
        event.add(EntityTypes.PLAYER, SpellBook.knownHolder());
        event.add(EntityTypes.PLAYER, SpellBook.selectedHolder());
    }

    /** Mana slowly refills: +2 every second (a full bar in under a minute). */
    private static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        Player player = event.player();
        if (event.side() == LogicalSide.SERVER && player.tickCount % 20 == 0) {
            Mana.add(player, Mana.REGEN_PER_SECOND);
        }
    }

    private static void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(ARCANE_STAFF);
            event.accept(MANA_SHARD);
            event.accept(MANA_POTION);
            for (RegistryObject<Item> scroll : SCROLLS) {
                event.accept(scroll);
            }
        }
    }
}
