# Backport notes: Excessive Utilities 1.21.1 NeoForge -> 1.20.1 Forge

Local-use backport. Branch: `port-1.20.1-forge`. Upstream: Berry-Club/Excessive-Utilities (LGPL-3.0-only).

## Target (taken from the user's pack)
- Minecraft 1.20.1, Forge 47.x (compiled against 47.4.0), Java 17
- Kotlin for Forge 4.12.0, Curios 5.14.1+1.20.1, JEI (compile-only API)
- The Aaron library is NOT in the pack, so the used parts get bundled instead of added as a new mod.

## Stages
| Stage | What compiles | Status |
|-------|---------------|--------|
| 0 | Only an empty stub @Mod class; checks the jar loads in the real pack | fixed after first test (see below) |
| 1 | Bundled Aaron subset + registries + simple blocks/items | 1.1 written (untested): 25 plain items, 14 metal/decor blocks, 11 colored families (176 blocks), creative tab |
| 2 | Networking (SimpleChannel), data components -> NBT, capabilities -> LazyOptional | pending |
| 3 | Block entities, menus, recipes | pending |
| 4 | Datagen/data JSON (singular folder names), data maps, AT (SRG names), mixins retarget, JEI/Curios compat | pending |

Raise `port_stage` in `gradle.properties` to widen compilation.

## Aaron library usage (what must be bundled)
248 files import it; 101 distinct symbols. Importing-file counts by package:
- `misc` (AaronExtensions / AaronDsls): 386 imports, the biggest chunk
- `container` 37, `menu` 24, `menu.textures` 23, `menu.components` 21
- `client` 21 (+ `client.render` 7), `serialization` 10 (StreamCodecs, 1.21-only)
- `block` 7, `registry` 6, `packet` 5 (+ `packet.c` 3), `block_walker` 5, `block_entity` 5
- `datagen` 4, `fake_player` 3, `command` 3, `actor` 2, `item` 1

Extension functions most used: `toComponent`, `isItem`, `isBlock`, `saveItems`, `loadItems`,
`isServerSide`, `getDefaultInstance`, `tell`, `isSameItemSameComponents` (needs NBT equivalent),
`saveEnergy`/`loadEnergy`, `withComponent` (needs NBT equivalent).

## Known 1.21 -> 1.20.1 changes to apply
- `ResourceLocation.fromNamespaceAndPath(a, b)` -> `ResourceLocation(a, b)`
- Data components -> item NBT (`getOrCreateTag`); StreamCodecs -> manual `FriendlyByteBuf` encode/decode
- NeoForge capabilities -> Forge `LazyOptional` + `ForgeCapabilities`
- `CustomPacketPayload`/`PayloadRegistrar` -> `SimpleChannel`
- NeoForge data maps -> custom reload listener / recipe type
- Data folders back to singular (`recipe` -> `recipes`, `loot_table` -> `loot_tables`, `tags/item` -> `tags/items`, ...)
- Access transformer: official names -> SRG names
- Mixins: re-target against 1.20.1 classes; Forge reads them from the `MixinConfigs` manifest attribute
- `net.neoforged.*` imports -> `net.minecraftforge.*`

## Log
- Stage 0 first test: game aborted at launch. The jar declared `mixins.excessive_utilities.json` (and the
  1.21 access transformer) while containing no classes. Fix: mixins/AT/data only ship from the stage that ports them,
  and a stub `@Mod` class gives Forge something to load.
- Stage 1.1: ported code now lives in `src/port/kotlin` (the 1.21.1 sources stay untouched in `src/main` as reference;
  files move over as they are ported). Only block loot tables (converted `loot_table` -> `loot_tables`) ship as data.
  Not yet ported: items/blocks with their own class, block entities, menus, recipes, tags (so no mining-tool tags yet),
  configs, Curios/JEI compat.
- Stage 1.1 first build: `Module was compiled with an incompatible version of Kotlin (2.2.0, expected 2.0.0)`.
  Kotlin for Forge 4.12.0 and its stdlib are built with Kotlin 2.2.x, so the Kotlin Gradle plugin was raised
  from 2.0.21 to 2.2.21.
- Stage 1.1 in-game test: pack loads, tab and blocks work. Fixes for what the test showed:
  * Lapis Caelestis white: its model is tinted (tintindex 0) and the tint is applied in code, so the block and item
    color handlers are registered in `client/ClientEvents.kt` (1.20.1 DyeColor gives `float[]`, not an ARGB int).
  * Lux Saber / Sonar Goggles / Precision Shears / Indexer Remote: tagged `not_yet_implemented` upstream (no model or
    texture exists there either); they are now hidden from the tab. Hardcoded set until tags are ported.
  * Tesseract invisible: its model is `builtin/entity`, drawn by a custom renderer. Ported `TesseractBEWLR` and a
    `TesseractItem` class (Forge 1.20.1 attaches item renderers from the Item). Config values are constants for now.
  * Models: `neoforge_data` (per-face light) is rewritten to `forge_data` at resource-processing time.
- Stage 1.2: mining tags. `minecraft:mineable/pickaxe` and `mineable/axe` (blocks) plus `planks` and `stone_bricks`
  (blocks and items), filtered to the blocks/items that exist so far and written to the 1.20.1 folder names
  (`tags/blocks`, `tags/items`). Tags are regenerated with the same filter whenever more blocks are ported.
  Not ported yet: the `c:` convention tags (1.20.1 uses `forge:`), enchantment/other tags.
- Stage 1.3 (batch A of functional blocks, no Aaron needed): Magical Wood, Ender Core (enchanting power 5/10), Blackout
  Curtain, Bedrockium Ingot (slows
  holders). Changes vs 1.21: `Properties.copy` instead of `ofFullCopy`; `strength()` instead of `destroyTime()`;
  lambdas instead of the access-transformed `Blocks::never`; `Block.appendHoverText` takes a nullable BlockGetter;
  `hasInfiniteMaterials()` became "player is in creative". Skipped for now: Semi-Permeable Glass (uses a collision-context
  entity accessor whose 1.20.1 name still has to be checked).
- `tools/gen_port_data.py` regenerates loot tables and tags from the registered names; run it after every batch.
- Compressed blocks dropped on purpose: the user's pack already has AllTheCompressed. They are not ported (the 80 blocks,
  their loot tables and the CompressedBlock class were removed again). Enchanting power of Magical Wood (5) and Ender
  Core (10) matches the 1.21.1 source; vanilla caps the table at 15 power, so 3 Magical Wood already give level 30.
- Aaron decision: the user chose to run Aaron as a separate mod. Official Aaron 1.20.1-Forge branch exists
  (Berry-Club/aaron-lib, LGPL-3.0, Forge 47.4.10, KFF 4.12.0, 68 files). 71 of the 101 symbols the mod imports already
  exist there; the 30 missing ones (toComponent, saveItems/loadItems, saveEnergy/loadEnergy, withComponent, ...) get a small
  shim in this repo. The jar is built by the user and placed in libs/aaron-1.20.1.jar; build.gradle then adds it as a
  compile dependency and mods.toml declares it mandatory. Without the jar, the build still works (stage 1.x parts).
- Stage 1.4 (first Aaron-dependent batch): Angel Block (+ placement item), Redstone Clock, Redstone Lantern, Conveyor Belt,
  Red Orchid. They use only Aaron symbols that already exist in 1.20.1 (`isBlock`, `isServerSide`). Differences from 1.21:
  Redstone Lantern uses `use()` (no useItemOn/useWithoutItem split); `shouldCheckWeakPower` takes LevelReader; Conveyor Belt
  speed is a constant (0.1) until the config system is ported; Angel Block does not yet teleport drops to the player
  (no BlockDropsEvent in Forge, needs a global loot modifier). Red Orchid placement uses `forge:ores/redstone`.
- Stage 1.4 build fixes: `Entity.onGround` is a private field in 1.20.1, so `onGround()` is called as a method;
  `shouldCheckWeakPower` takes `SignalGetter` in Forge 47 (not LevelReader); the Aaron jar is built with a pre-release Kotlin,
  so `-Xskip-prerelease-check -Xskip-metadata-version-check` are added to compileKotlin.
- Stage 1.4 tested OK in-game (Redstone Lantern, Conveyor Belt, Red Orchid). Angel Block and Redstone Clock were removed
  on purpose: the user's pack already has them in another mod (Utilitarian).
- Stage 1.5: Angel Block restored (the user's Utilitarian mod does not behave the same way; only Redstone Clock stays removed).
  Added Trowel and Glass Cutter. Forge 1.20.1 has no BlockDropsEvent, so a global loot modifier (`ToolDropsModifier`,
  registered as `excessive_utilities:tool_drops`, enabled via `data/forge/loot_modifiers/global_loot_modifiers.json`)
  replaces the three handlers: Trowel/Glass Cutter re-roll drops with a Silk Touch netherite tool (a plain item, so no
  recursion), Angel Block puts drops straight into the breaker's inventory. Tags `excessive_utilities:mineable/trowel`
  (= #minecraft:mineable/shovel) and `mineable/glass_cutter` (= #forge:glass, #forge:glass_panes) are hand-written JSON.
- Stage 1.6 (larger batch): config system, translation keys, shim and more content.
  * `config/ServerConfig.kt` + `ClientConfig.kt`: mechanical port to `ForgeConfigSpec` (all ~100 options of the original);
    registered in the mod entry point; `ModConfigEvent` listeners in `event/CommonEvents.kt`. Conveyor Belt now reads its config.
  * `datagen/language/Mod*Lang.kt`: only the `const val` translation keys of the original (the datagen is not ported;
    the generated `en_us.json` from the 1.21 source is reused as is).
  * `util/AaronShim.kt`: `String.toComponent(args)` (missing in the 1.20.1 Aaron). More shims get added here as needed.
  * `attachment/SoulDebt.kt`: only the `OnDeathConfig` enum (needed by the config); the attachment itself comes later.
  * New content: Magical Apple (enchant seed rerolled through `onEnchantmentPerformed(EMPTY, 0)`), Compound Bow (arrows get
    no gravity via `EntityJoinLevelEvent`, since `BowItem.createProjectile` does not exist), Speed Upgrade x3 (glint via
    `isFoil`), Moon Stone Ore x2, Ender Lily, five semi-permeable glasses (Ethereal/Ineffable families).
- Stage 1.6 build fix: `ModConfig.spec` is a private field in Forge, so the getter `getSpec()` is called.
- Stage 1.6 fixes after testing: glass blocks rendered black (transparent texture pixels on the solid layer) -> explicit
  `ItemBlockRenderTypes.setRenderLayer(.., translucent)` in client setup; Compound Bow had no pull animation -> the
  `pull`/`pulling` item predicates are registered by hand (`ItemProperties.register`), vanilla only does this for its own bow.
  Semi-permeable behaviour (pass through / pass through when sneaking for the inverted ones) confirmed in game.
- Stage 1.7: fixes + tools.
  * Fixes: Magical Apple message sent only on the server (was shown twice); Dark Ineffable Glass screen overlay replaced by a
    translucent black tint (`RenderBlockScreenEffectEvent`, cancelled + own quad); the other glasses keep the vanilla overlay.
    Ender Lily bone meal is by design (the original only allows it when age > 0 and it makes the lily *younger*), not a bug.
  * `util/ItemNbt.kt`: item NBT helpers standing in for data components (first user: Sun Crystal "charge").
  * Tools: 6 Sickles (radius per tier, durabilities as original; `DiggerItem` + `mineable/sickle` tag), Fire Axe (own flood fill
    instead of Aaron's BlockWalker), Healing Axe and Reversing Hoe (reach attributes through `ForgeMod.ENTITY_REACH`/`BLOCK_REACH`;
    the reversing hoe's data map is hardcoded with its default entries), Sun Crystal (tinted via item color handler).
    Unbreakable tools override `canBeDepleted() = false`. Unstable/Opinium tiers use an empty repair ingredient for now.
- Stage 1.7 build fix: 1.20.1 has no `EntityTypeTags.UNDEAD`; the Healing Axe checks `LivingEntity.mobType == MobType.UNDEAD`.
- Stage 1.8: 8 stone decor blocks, 13 plain glasses (`PlainGlassBlock`, translucent layer set in ClientEvents) and Sandy Glass
  (a plain block in the original too), Biome Marker (biome id stored as NBT string), Portable Scanner,
  Destruction Pickaxe and Erosion Shovel (target tags `destruction_pickaxe_target` / `erosion_shovel_target`; "no drops" handled
  in `ToolDropsModifier`; 4 extra block reach through `ForgeMod.BLOCK_REACH`).
  `tools/gen_port_data.py` now also reads the `PLAIN_GLASSES` name list (it had skipped those loot tables).
- Stage 1.9: crafting recipes + glass suffocation fix.
  * Bug: walking through a semi-permeable glass hurt the player (suffocation) and showed the "in a block" overlay. Cause: 1.20.1
    `Properties.copy` does not copy isSuffocating/isViewBlocking/isRedstoneConductor/isValidSpawn (1.21 `ofFullCopy` does). Fixed in
    `block/GlassProperties.kt`, used by all glasses. Dark Ineffable Glass keeps isViewBlocking = true so its dark tint overlay still shows;
    the other glasses no longer show the overlay symbol (as in the original).
  * `tools/gen_port_recipes.py` converts the vanilla-type recipes (shaped/shapeless/smelting) from `recipe/` to `recipes/`:
    result `{"id"}` -> `{"item"}`, `c:` tags -> `forge:` tags (or the plain vanilla item where Forge has no tag), enchantment-component
    ingredients -> `forge:partial_nbt`. Recipes needing unported items/types are skipped and get converted when those arrive
    (re-run `gen_port_data.py` then `gen_port_recipes.py`). The script also writes the `speed_upgrades` item tag.
    Not converted by design (own recipe types, come with their systems): keep_paintbrush, crusher, shaped_unstable, qed, resonator,
    enchanter, fuels, world interaction, division, snow globe, glass cutter damage.
- Stage 1.10: Paintbrush (+ colored-block recipes), Builders Wand / Destruction Wand (+ creative versions).
  * Paintbrush: color kept as NBT int ("color"); the `c:dyed/<color>` block tags do not exist on Forge 1.20.1, so the color of a
    block is read from its id; painting targets are checked with Forge/vanilla tags (colored redstone blocks, redstone lamps and
    soul sand are not ported yet). Painting a block now returns success (the original returned false after success).
  * `recipe/KeepPaintbrushRecipe` + `registry/ModRecipeSerializers`: shaped recipe that hands the brush back; reads the nested 1.21 JSON.
    230 recipes are converted now (`tools/gen_port_recipes.py` also handles `keep_paintbrush`).
  * Wands: volume passed to the constructor (AMOUNT_BLOCKS component); `util/BlockSearch.kt` replaces Aaron's `BlockWalker.Builder`;
    Destruction Wand listens to `BlockEvent.BreakEvent` (registered in CommonEvents).
  * Heating Coil is deferred: its fuel consumption is done by a mixin in the original (needs the mixin stage), otherwise it would burn forever.
- Stage 1.10 build fix: `Direction.normal` is a `Vec3i`, so `BlockSearch.locate` takes `List<Vec3i>` offsets.
- Stage 2.0: machine foundation + first generators (Furnace, Survivalist, Overclocked).
  * Grid Power: `handler/grid_power/*` ported (SavedData `eu_grid_power_handler`, ticked from `TickEvent.ServerTickEvent` END in CommonEvents);
    `packet/ModPacketHandler` is a Forge SimpleChannel built on Aaron's `AaronPacketRegistrar`; `UpdateGridPowerPacket` (S2C) registered on FMLCommonSetupEvent.
  * `GpDrainBlockEntity`, `GeneratorBlockEntity`, `GeneratorContainer`, `FurnaceFuelGeneratorBlockEntity`: energy/items exposed through
    Forge capabilities (`LazyOptional`, invalidated in `invalidateCaps`); NBT via `util/BlockEntityShim` (saveItems/loadItems/saveEnergy/loadEnergy).
  * `GeneratorBlock`: opens menus with `player.openMenu`; own ticker (BaseEntityBlock.createTickerHelper is protected in 1.20.1).
  * Menu/screen: `SingleItemGeneratorMenu/Screen`, own `ContainerSlot` (Slot#mayPlace ignores the container in 1.20.1), simplified
    `ExcessiveUtilitiesScreen` (plain text labels instead of TexturedLabel), `EnergyBar` uses plain `blit` of `textures/gui/sprites/energy.png`.
  * Registries: `ModBlockEntityTypes`, `ModMenuTypes` (+ screens on FMLClientSetupEvent), `ModItemTags.SPEED_UPGRADES`.
  * Deferred: Rainbow Generator network hook, Heating Coil special case (needs mixin).
- Stage 2.0 fixes: explicit types on the generator registrations (Kotlin could not infer the circular
  ModBlocks <-> ModBlockEntityTypes references); GUI labels at vanilla positions (inventory label 3px higher);
  Speed Upgrade textures widened by one middle column so they are centred.
- Stage 2.1: the other fuel generators.
  * Culinary, Disenchantment (single item); Ender, Explosive, Pink, Frosty, Halitosis, Nether Star, Death (data-driven single item);
    Magmatic (fluid only); Slimy, Heated Redstone (item + fluid).
  * Fuel recipes: `recipe/machine/generator_fuel/*` with JSON serializers (fromJson/fromNetwork/toNetwork) and `ModRecipeTypes`.
    `SizedFluidIngredient` is a small stand-in (`{"tag"|"fluid", "amount"}`). `tools/gen_port_recipes.py` converts the fuel JSONs
    (c:lava -> minecraft:lava, c:milk -> forge:milk, c:dyed/pink -> list of vanilla pink items, c:foods/cooked_meat -> cooked meats).
  * Fluid generators: `FluidTank` exposed via `getFluidHandler` in `GeneratorBlockEntity`; synced with the block update packet;
    menus are `IForgeMenuType` reading the block position; `GeneratorBlock` opens menus with `NetworkHooks.openScreen(player, be, pos)`.
  * Culinary: 1.20.1 food stores a saturation modifier; saturation = nutrition * modifier * 2 (what 1.21 stores).
  * Disenchantment: `EnchantmentHelper.getEnchantments`, weight from `Enchantment.rarity.weight`.
  * Doom effect + `damage_type/doom.json` + vanilla damage type tags; `ModDamageTypes.source` builds the DamageSource from the registry.
  * Nether Star / Death particles: 1.20.1 ENTITY_EFFECT takes the colour in the speed arguments.
  * Deferred: Potion Generator (1.20.1 keeps the brewing mixes in a private field of PotionBrewing; needs an access transformer),
    Rainbow Generator (needs Potion and its network handler).
- Stage 2.1 follow-up (user testing):
  * Widget tooltips (energy/fluid bars) drawn by `ExcessiveUtilitiesScreen.render` after the slots (`DeferredTooltip`);
    drawing them inside renderWidget made the item icons brighter.
  * Item + fluid generators: input slot at 47,46 (the 1.21 menu puts it at 68,46, on top of the tank in the texture).
  * Clicking the tank with a bucket empties it into the tank (`clickMenuButton`, sent with `handleInventoryButtonClick`).
  * Generators keep crafting leftovers (`consumeInputItem`: empty buckets, bowls, bottles); leftovers can be pulled
    out of the input slot by pipes/hoppers.
  * Pink Generator: any item whose id has the word "pink" burns like a pink dye (stand-in for c:dyed/pink).
  * `EXTRA_FUELS` in `tools/gen_port_recipes.py`: optional item tags + recipes for modded explosives and Create Dragons Plus'
    dragon's breath bucket (found by scanning the language files of the user's mods).
- Stage 2.2: Grid Power producers.
  * `GpSourceBlockEntity` (adds the generation to the owner's grid each tick) and `block/mill/*`: Manual, Water, Wind, Fire,
    Lava, Dragon Egg and Creative Mills, Solar and Lunar Panels (one `gp_panel` block entity type; day/night read from the block).
  * Manual Mill: cranking stops when the player looks away (`Player.pick` replaces Aaron's getPovResult); gear drawn by
    `ManualMillBER`; the item uses `ManualMillBlockItem` + `ManualMillItemRenderer` (builtin/entity model).
  * GP HUD: `GridPowerOverlay` (RegisterGuiOverlaysEvent) shows usage/capacity while holding a
    `render_gp_while_holding` item or looking at a `render_gp_while_looking_at` block (tags with optional entries).
  * Power Manager item: lists producers and consumers in chat.
- Stage 2.3: machines (Crusher, Furnace, Enchanter, Resonator).
  * `block/machine`: `GpDrainBlock` (owner, ticker, drops, opens the screen) and `FacingMachineBlock` (facing + lit/enabled;
    the property comes from a function because createBlockStateDefinition runs inside the Block constructor).
  * `block_entity/machine`: `MachineBlockEntity` (energy/item capabilities, output-only item handler), `SimpleMachineBlockEntity`
    + `EUFurnaceBlockEntity`, `CrusherBlockEntity`, `EnchanterBlockEntity`, `ResonatorBlockEntity`.
  * Recipes with JSON serializers: `CrusherRecipe`, `EnchanterRecipe` (`CountedIngredient` stands in for SizedIngredient),
    `ResonatorRecipe`; converter handles them (1.21 `{"id","count"}` stacks -> `{"item","count"}`).
  * `ProgressArrow` draws the arrow sprites as plain textures.
  * `util/IntSyncedData`: 1.20.1 sends menu data slots as shorts, so energy above 32767 arrived wrong. Every menu
    (generators included) now sends each int as two 16-bit slots.
- Crusher fallbacks: any `forge:ores/<name>` item gives 2 of `forge:raw_materials|gems|dusts/<name>`; any item whose single-item
  shapeless crafting recipe makes a dye gives double the dye (mod flowers). Results cached (cleared on TagsUpdatedEvent).
  Enchanter bookshelf ingredient -> `forge:bookshelves`. Machine GUI output slots redrawn at 18px (`tools/shrink_output_slots.py`).
- Stage 2.4: colored redstone blocks / lamps / soul sand (paintbrush too), spikes, storage, spawn blockers.
  * Spikes: `setLastHurtByPlayer(fakePlayer)` replaces the protected lastHurtByPlayerTime.
  * Storage: Mini Chest, Slightly Larger Chest, Creative Chest (endless copies to pipes), Trash Cans (item/chest/fluid/energy;
    no filter slot until filters exist), Drums (`ConfigurableFluidTank`; fluid kept on the item via copy_nbt -> BlockEntityTag.Tank,
    converted in gen_port_data; tinted by fluid colour; tooltip shows the fluid). Player Chest is a plain block in the original.
  * Magnum Torch / Chandelier: `SpawnBlockerRegistry` (positions per level, filled from block entity load/unload) instead of the
    Level mixin; denies monster SpawnPlacementCheck in range. The range wireframe renderer is not ported.
  * OBJ models: build.gradle rewrites `neoforge:obj` -> `forge:obj` and `neoforge_TintIndex` -> `forge_TintIndex`.
- Stage 2.5: QED, Ender Flux Crystal, Filing Cabinets, Peaceful Table, Mechanical Miner and User.
  * `QedRecipe` keeps its pattern as a vanilla `ShapedRecipe` (1.20.1 has no ShapedRecipePattern); the port's JSON uses the
    vanilla shaped fields at the top level plus `crystal_ticks`. Converter: potion component ingredients -> `forge:partial_nbt`
    `{Potion:"..."}`. Pipes can take the QED output. QED GUI output slot shrunk to 18px.
  * Filing Cabinets key the stored variants by the stack's NBT (1.21: data components). Right-click shows count / capacity.
  * Peaceful Table: FakePlayerFactory player; loot through `lootData` + `ForgeHooks.onLivingDrops`; accepts `SwordItem` or
    `forge:tools/swords`; sword wear goes through `Item#damageItem` + `ItemStack#hurt` (Unbreaking, modded tools, no fake
    player stats/advancements). Jockey riders/mounts are discarded.
  * Mechanical Miner/User: `MechanicalInteractorBlock` extends `GpDrainBlock`. `util/ItemCatcher` replaces Aaron's ItemCatcher
    (cancels ItemEntity joins at highest priority while catching). The User has its own FakePlayer subclass (full attack
    strength) and applies the held item's attribute modifiers by hand, since fake players never tick. 1.20.1 `BlockState#use`
    replaces useItemOn/useWithoutItem. Buttons use vanilla `clickMenuButton` (id = button * 2 + shift) and vanilla Buttons.
- Fixes after 2.5:
  * Loot tables: 1.21 block predicates (`"blocks": "#c:end_stones"`) made the Ender Lily table invalid (no drops at all);
    gen_port_data converts them to `{"tag": "forge:end_stones"}`.
  * Mechanical Miner/User grids moved up 10px (centred between the title and the inventory label / buttons).
  * Player Chest implemented (Extra Utilities 2 behaviour; unfinished in the original): `PlayerChestBlockEntity` links to the
    placer's 36 main slots while they are online (pipes + a 4-row chest screen). Shown in the creative tab again.
  * Animated lids for the Trash Chest and Player Chest: `ChestLid` (opener count sent by block event, vanilla
    ChestLidController) + `ChestLidRenderer`. Their blockstates are overridden in `src/port/resources/assets` to point at
    body-only models; the lid models are loaded with ModelEvent.RegisterAdditional. build.gradle drops the src/main or
    src/generated copy of any asset that src/port/resources also has.
- Stage 2.6: logistics.
  * Transfer Pipe (wrench toggles a side: Pipe Wrench, `forge:tools/wrench`, `forge:wrenches`), Item/Fluid/Energy Transfer and
    Retrieval Nodes (`block_entity/transfer_node`): ping search (random, depth-first, breadth-first), upgrades (speed, stack,
    creative, world interaction, search, pseudo round robin, Ender Transmitter/Receiver). Capabilities through `util/Caps`.
    Node particles are sent by the server (`sendParticles`) instead of a packet. Node screens show the ping position; the fluid
    node shows its buffer (fluid id + amount synced as data).
  * World Interaction Upgrade recipes: `WorldInteractionItemRecipe` / `WorldInteractionFluidRecipe` (JSON `on`, `adjacent`,
    `behind`: block id or `#tag`); converter maps `c:` tags.
  * Item and Fluid Filters: data in the stack NBT (`Filter.Items`, `Filter.Flags`); `menu/filter` with vanilla menu buttons.
  * Ender Transmitter/Receiver: frequency in the stack NBT; name set through `ConfigureEnderFrequencyPacket` (c2s);
    `EnderFrequencyNetwork` rebuilt in memory as receivers load (the original saved nothing either).
  * Wireless FE Battery/Transmitter: network per owner, in memory, filled as batteries load. The transmitter caches positions,
    not handlers.
  * Flat Transfer Nodes: `FlatTransferNodeEntity` (+ renderer, menu); right-click with a wrench/flat node opens the filter,
    left-click removes it. Unlike the original, the filter in its slot is applied.
  * Transfer Filter, Transfer Pipe Filter and Indexer are unfinished in the original: plain blocks, hidden.
- Stage 2.7: quarries, Ender Collector, Ender Porcupine.
  * Ender Quarry (`block_entity/quarry`): fence loop or Ender Markers; upgrades chained through Upgrade Bases (several bases
    allowed); the type comes from the block, not NBT. Scans at most 4096 positions per advance (the original could scan a
    whole empty area in one tick) and does not spend FE on skipped positions. Tag fix: `short_grass` -> `grass` (1.20.1 id).
  * Quantum Quarry + Actuators: three hidden dimensions (`data/excessive_utilities/dimension/quantum_quarry*.json`) with
    `QuantumQuarryBiomeSource` (registered in `ModWorldgen`, 1.20.1 Codec instead of MapCodec). Chunks are claimed in memory
    and reclaimed after a restart; region tickets keep the target loaded. Biome Marker = biome filter; Item Filter; enchanted
    book (Efficiency speeds it up).
  * Ender Collector; Ender Porcupine (proxy capabilities per side, offsets clamped to +-64, linked block never itself).
    The porcupine now uses `GpDrainBlock` so its GP cost applies.

## Stage 2.8 — creative blocks, redstone clock, spawner, snow globe

- Creative Energy Source: endless FE, pushes to every neighbour each tick.
- Creative Harvest: right-click with a block to mimic it; breaking it gives that block's drops and keeps the block
  (sneak to really break). BER shows the block icon on open horizontal sides.
- Redstone Clock: while powered, 1-tick pulse every second.
- Resturbed Mob Spawner: Forge `BaseSpawner` subclass; spawn egg sets the mob; redstone stops it; breaking keeps the
  spawner data (loot `copy_nbt` into `BlockEntityTag`). Own renderer for the spinning mob.
- Magical Snow Globe: progress lives in `BlockEntityTag.Progress` (1.21: data component). Checks the biome every
  200 ticks while in an inventory; needs 7 of 12 biome types. `excessive_utilities:snow_globe` recipe = shaped recipe that
  only accepts a finished globe (used by the Quantum Quarry).
- Plain blocks like the original: scanner, ender_thermic_pump (hidden), trading_post, terraformer, climograph_base_unit,
  antenna, cooler, dehostilifier, dehumidifier, heater, humidifier, magic_absorption, magic_infuser (hidden, unfinished
  in the original too). Ender Quarry and Quantum Quarry recipes now convert.

## Stage 2.9a — curses, soul fragments, unstable ingot, division sigil, materials

- NBT instead of data components: Countdown/CraftedInMenu (Unstable Ingot), RemainingUses/Inverted (Division Sigil; no
  RemainingUses = full 256), OpiniumTier (Opinium Core), Energy (Heating Coil), Owner (Red Coal). The recipe converter
  turns the component ingredients/results into `forge:partial_nbt` / result `nbt` (also EntityType, RingType, Broken
  for the lassos, angel rings and watering can of the next part).
- `shaped_unstable` and `shaped_division` recipe types ported (all `unstable/` and `division/` recipes now load).
- Cursed Earth + curse: the cursed flag is in the entity's persistent NBT; smoke particles are sent from the server (the
  flag is not synced); deeper sounds via PlaySoundAtEntityEvent. The 1.21 dark tint of cursed mobs (mixin) is not ported.
- Soul debt: kept in the player's persisted NBT; the max-health modifier is re-applied on respawn/login.
- Kikoku: soul rending is tied to the item (1.21: an attribute). LivingHurtEvent instead of LivingIncomingDamageEvent.
- Red Coal / Heating Coil without mixins: Red Coal uses Forge's getBurnTime (the furnace asks with its recipe type only
  when it really burns the fuel); the Heating Coil is its own "crafting remaining item" with less FE.
- Warden's Wake: dropped when a digging Warden is discarded (EntityLeaveLevelEvent) instead of a mixin.
- Inversion ritual: in-memory manager ticked by LevelTickEvent (1.21: Aaron's level actors). Enemy weights hardcoded
  (no data maps in 1.20.1; bogged left out).
- Loot modifiers: own `excessive_utilities:add_table` (Forge 1.20.1 has none) for sigils in structures, Drop of Evil from
  wither skeletons, soul fragments, resonating crystals. The resonating crystal modifier now uses any_of for the two ores
  (the 1.21 data AND-ed them, so it never fired) and skips Silk Touch.
- Loot converter: 1.21 enchantment tool predicates converted (Cursed Earth's silk touch drop).

## Stage 2.9b — watering cans, lassos, boomerang, bag of holding, rings

- Watering Can / Reinforced: NBT Water (mB) and Broken; durability bar shows the water.
- Golden / Cursed Lasso: NBT Entity + EntityType (recipes for rings check EntityType). Bosses can't be caught
  (Forge 1.20.1 has no capturing_not_supported tag).
- Magical Boomerang: entity ported; the five enchantments are real Enchantment classes (1.21: data-driven). In this port
  they can be got from an enchanting table (in 1.21 only via commands). Boomerang drags item and XP entities back.
- Bag of Holding: vanilla 6-row chest menu over world-saved contents (NBT BagId); closes if the bag leaves the hand.
- Rings (Curios ring slot; data/curios tags and slot files copied): Chicken Wing and Flying Squid work worn or carried
  (NBT Charge), jump key synced to the server with a packet. Angel Ring gives creative flight (abilities.mayfly, only
  removes flight it gave) while worn and the Grid Power holds; NBT RingType. The wing model drawn on the player is not
  ported (only the item texture changes with the type).

## Stage 2.10a — generators, sound muffler, compressed blocks, dimensions

- Potion Generator: brewing steps read from vanilla PotionBrewing by reflection (the mix list is private in 1.20.1);
  Forge brewing recipes of other mods are not counted.
- Rainbow Generator (+ decorative slabs): per-owner network of generators; rays drawn like the dying Ender Dragon's.
- Sound Muffler: client PlaySoundEvent + server VanillaGameEvent (vibrations), positions tracked per level (no mixin).
- Compressed cobblestone/cobbled deepslate/dirt/sand/gravel (1-16).
- Damage Glass Cutter recipe type (Ender Shards).
- The Depths (dimension, biome, noise settings, carver, ores, ancient cities, pillar/stalactite/sculk features, room
  structure, Grue darkness damage) and The Last Millennium (flat world, per-player island). Worldgen JSONs copied as-is
  (they are 1.20.1-compatible); structure templates rewritten by tools/port_structures.py (tuff blocks -> deepslate,
  DataVersion 1.20.1). The Last Millennium uses the overworld sky effects (the 1.21 data names its own, never registered).
- Overworld worldgen added via Forge biome modifiers: Red Orchids next to redstone ore, Ender Lilies on outer End islands.
- Not ported: /tlm command, dimension advancements, the Anvil "infinite enchant stacking" mixin, cursed mob tint.

## Stage 2.10b — JEI and area preview

- JEI plugin: Crusher, Enchanter, Resonator, QED, item / fluid / item+fluid generator fuels (catalysts = the machines and
  generators). The crafting-table recipe types (unstable, division, snow globe, glass cutter) are ShapedRecipe subclasses
  and show up as normal crafting. Subtypes by NBT: Opinium Core, Angel Ring, Unstable Ingot, Division Sigil.
- Magnum Torch / Chandelier: holding one shows the protected area of placed ones (plain line box; 1.21 draws it through
  walls).
- Visuals not ported: Angel Ring wings on the player, ring recharge bar, builder/destruction wand preview, the QED /
  Ender Quarry / Ender Collector / Ender Porcupine block entity renderers.
- Worldgen fix: 1.20.1 int/float providers need the "value" wrapper (`{"type": "minecraft:uniform", "value": {...}}`);
  tools/port_worldgen.py adds it (the Depths carver and gold ore placement failed to load and blocked worlds).

## Test feedback round 1

- Creative Chest: lid animation and chest sounds (body/lid models split like the Player Chest).
- Creative Harvest: breaking it no longer removes it on the client (it showed stone until reloaded).
- Compressed blocks removed (the modpack uses All The Compressed).
- Resturbed Mob Spawner: no jitter of the mob inside while switched off by redstone.
- Magical Snow Globe: biome kinds match vanilla, Forge and "c" tags plus id keywords and climate, so modded
  biomes count. Old progress keys still load.
- Unstable Ingot: if the crafted event missed it, it takes the first open screen; with none open it explodes.
- Chicken Wing / Flying Squid rings only work worn in a Curios ring slot.
