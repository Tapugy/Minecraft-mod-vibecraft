# VibeCraft

Ten new Minecraft dimensions, 185 blocks, 122 items and 30 mobs — plus dimensional
rifts that tear open in the Overworld and leak pieces of those dimensions into your
world. Built for **Minecraft 26.3** with **Fabric**.

Inspired by the chaos of the classic Crazy Craft packs: exaggerated dimensions, silly
mobs, boss fights, and a world that stops being vanilla after a few hours.

---

## Quick start

Requirements: **JDK 25** and internet access for the first build.

```bash
./run.sh            # macOS / Linux - builds and launches the game
./run.sh --server   # dedicated server
```

Windows:

```
run.bat
run.bat --server
```

The first launch downloads Minecraft, Fabric and the mappings, so it takes a few
minutes. After that it is fast.

### JDK 25

The build targets Java 25 (Minecraft 26.3 requirement). On macOS with Homebrew:

```bash
brew install openjdk@25
export JAVA_HOME=/opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home
```

`run.sh` and `gradlew` pick up `JAVA_HOME` automatically.

### Building a jar for a normal launcher

```bash
./gradlew build
```

The jar lands in `build/libs/vibecraft-1.0.0.jar`. Drop it into `mods/` together with
Fabric API for 26.3.

---

## The ten dimensions

| Dimension | Theme | Boss |
| --- | --- | --- |
| Verdant Hollow | overgrown jungle, giant moss | Hollow Warden |
| Emberfall | volcanic, lava seas | Ember Tyrant |
| Frostmire | frozen tundra | Rime Colossus |
| Crystal Spires | amethyst, floating shards | Prism Matriarch |
| Mushroom Depths | giant fungi, spores | Myconid King |
| Skybound Isles | floating islands | Tempest Roc |
| Sunken Abyss | flooded ruins | Abyssal Leviathan |
| Clockwork Foundry | copper machinery | Foreman Prime |
| Voidscar | void, obsidian | The Unmade |
| Candy Chaos | candy land | Sugar Overlord |

Each dimension has its own stone, substone, bricks, tiles, pillar, plating, vent,
glowstone, ore, crystal block, crystal cluster, turf, path and portal frame — 14 blocks
each, 140 in total, plus 45 shared blocks.

## Mobs

Every dimension has three mobs: a hostile, a passive breeder, and a boss.

* Hostiles melee, wander and aggro on players.
* Passives can be bred with that dimension's fruit.
* Bosses have 160 HP, an aura that applies Weakness/Nausea, regeneration, and drop a
  **Heart Container**.

## Progression

1. Mine **Vibe Ore** and **Rift Ore** in the Overworld.
2. Craft a dimension's **Key** (shimmering, one per dimension).
3. Build the portal frame and walk through — the key is consumed on entry.
4. Beat the boss for a Heart Container: permanent +4 max health each.
5. Eat dimension fruit for short, themed buffs.

## Dimensional bleed

Every few minutes a rift tears open near a random player in the Overworld. It:

* replaces terrain with that dimension's blocks,
* spawns a ring of portal blocks,
* spawns 3-5 mobs and sometimes the dimension's boss,
* collapses after a few minutes, leaving the blocks behind.

Rifts are the main replayability engine: they are random, escalating, and they change
the Overworld permanently.

Commands:

```
/vibecraft bleed start|stop|status|cooldown <ticks>
/vibecraft goto <dimension>
/vibecraft rifts
```

Press **R** (Rift Sense) to see how many rifts are open.

## Changed game mechanics

* Heart Containers permanently raise max health.
* Dimension fruit grants themed effects (Regeneration, Fire Resistance, Speed, Luck,
  Night Vision, Slow Falling, Water Breathing, Haste, Invisibility, Absorption).
* Bosses are persistent, unpushable, and regenerate.
* Portals are key-gated, so exploration has a real lock-and-key loop.

## Regenerating assets

All textures, models, worldgen JSON and lang keys are generated:

```bash
python3 tools/gen_assets.py
```

Requires `Pillow` (`pip3 install pillow`). Textures are 32x32 for blocks/items and
64x64 for entities, drawn procedurally from per-dimension palettes.

## Project layout

```
src/main/java/com/vibecraft/
  VibeCraft.java          entrypoint
  VCDimensions.java       the ten dimension definitions
  VCBlocks.java           block registry
  VCItems.java            item registry
  VCEntities.java         entity registry
  VCRegistry.java         deferred registration helper
  block/                  portal, glow and cluster blocks
  entity/                 monster, passive and boss behaviour
  event/                  bleed manager + mechanics
  command/                /vibecraft
  worldgen/               custom features
src/client/java/com/vibecraft/client/
  VibeCraftClient.java    renderers, keybind
  model/                  shared humanoid model
  render/                 the three renderers
src/main/resources/
  assets/vibecraft/       textures, models, lang, icon
  data/vibecraft/         dimension, dimension_type, worldgen JSON
tools/gen_assets.py       asset generator
```

## Credits

Inspired by the Crazy Craft mod pack tradition. Not affiliated with Mojang, Microsoft
or the Crazy Craft team. MIT licensed.