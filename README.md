# Arcane Wands

A Forge mod for **Minecraft 26.2** (Forge 65.1.10): one magic staff, seven spells and a mana bar.

## The Arcane Staff
- **Right-click** to cast the selected spell.
- **Hold Ctrl and scroll the mouse wheel** to switch to the next spell on your staff. (Your hotbar doesn't move while you do it.)
- The selected spell's name shows next to the mana bar, and pops up above the hotbar when you switch.
- **Spell bar:** while you hold the staff, a small second hotbar runs down the left side of the screen with all 7 spells, and the mana bar sits right under it. It only shows the spells on the staff you're holding, so it grows as you add scrolls. The selected one has a glowing frame, and spells you can't afford right now are tinted red.

**Recipe** (crafting table):
```
 .  Amethyst  Gold
 .  Stick     Amethyst
Stick  .      .
```

## Mana
You have **100 mana**: the blue bar on the left side of the screen, under the spell bar. It refills by 2 every second. **Mana Shards** give 40 mana back instantly (right-click). Craft one from **1 Amethyst Shard + 1 Lapis Lazuli** (any order), or find them in Wizard Towers. A **Mana Potion** fills your mana all the way to 100. Craft it from a glass bottle, 2 Mana Shards and glowstone dust (any order), or find one in a Wizard Tower. Creative mode has unlimited mana.

## Spells
A new staff only has **Fireball** (in Creative mode you have every spell, for testing). Spells are stored **on the staff**, not on you. To add one:
1. Put the **Arcane Staff** in the left slot of an **anvil**.
2. Put a **Spell Scroll** in the right slot.
3. Take the staff out (costs **5 levels** and uses the scroll). The new spell is selected right away.

Right-clicking a scroll does nothing on its own; it has to go on a staff. The staff's tooltip lists its spells. A staff that already has a spell won't take that scroll again.

**Durability:** the staff has **300 durability**, and every cast uses 1. Repair it in an anvil with **Amethyst Shards** (or combine two staffs). If it breaks, its spells are gone, so keep it repaired!

| Spell | What it does | Mana | Recharge |
|---|---|---|---|
| Fireball | Shoots a fireball | 15 | 0.5 s |
| Frost Blast | Damages, slows and freezes mobs in front of you | 20 | 1 s |
| Wind Dash | Launches you forward, then Slow Falling | 15 | 1 s |
| Healing | Heals 3 hearts + Regeneration | 30 | 3 s |
| Blink | Teleports you up to 16 blocks where you look | 20 | 1 s |
| Guardian Shield | Resistance II (10 s) + 2 extra golden hearts | 40 | 10 s |
| Lightning | Lightning strikes where you look (up to 40 blocks) | 35 | 2 s |

## Where to find Spell Scrolls
- **Wizard Towers:** stone towers with a purple room and an amethyst roof (designed by itzelyar), in forests, taigas, plains, meadows and savannas. Climb up to the purple room. **5 witches guard the chest** (they never despawn). The chest has **1–2 scrolls**, Mana Shards and more.
- **Evokers:** 25% chance to drop a Lightning, Blink or Guardian Shield scroll.
- **Witches:** 8% chance to drop a Healing or Frost Blast scroll, or a Mana Shard.

Tip: `/locate structure arcanewands:wizard_tower`

## Getting the .jar
Upload all files (including the hidden `.github` folder) to a GitHub repository. The **Actions** tab builds the mod. Download **arcanewands-jar** from a green run.
