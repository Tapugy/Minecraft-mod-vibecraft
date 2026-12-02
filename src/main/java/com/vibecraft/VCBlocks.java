package com.vibecraft;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import com.vibecraft.block.VCClusterBlock;
import com.vibecraft.block.VCGlowBlock;
import com.vibecraft.block.VCPortalBlock;

/**
 * Every block in VibeCraft. Blocks are plain instances registered in a fixed order;
 * the matching {@link BlockItem} is created automatically so nothing is missing from
 * the creative tab.
 */
public final class VCBlocks {
	private static final Map<String, Block> BLOCKS = new LinkedHashMap<>();

	private VCBlocks() {
	}

	public static Block base(String dim) {
		return get(dim + "_base");
	}

	public static Block sub(String dim) {
		return get(dim + "_sub");
	}

	public static Block grass(String dim) {
		return get(dim + "_grass_top");
	}

	public static Block path(String dim) {
		return get(dim + "_path");
	}

	public static Block ore(String dim) {
		return get(dim + "_ore");
	}

	public static Block crystal(String dim) {
		return get(dim + "_crystal_block");
	}

	public static Block cluster(String dim) {
		return get(dim + "_crystal_cluster");
	}

	public static Block glow(String dim) {
		return get(dim + "_glow");
	}

	public static Block portal(String dim) {
		return get(dim + "_portal");
	}

	public static Block get(String name) {
		Block block = BLOCKS.get(name);
		if (block == null) {
			throw new IllegalStateException("Unknown VibeCraft block " + name);
		}
		return block;
	}

	public static Map<String, Block> all() {
		return BLOCKS;
	}

	private static ResourceKey<Block> pendingId;

	private static Block reg(String name, Supplier<Block> factory) {
		pendingId = VCRegistry.key(Registries.BLOCK, name);
		Block block = factory.get();
		BLOCKS.put(name, block);
		ResourceKey<Item> itemKey = VCRegistry.key(net.minecraft.core.registries.Registries.ITEM, name);
		Item item = new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix());
		VCRegistry.add(net.minecraft.core.registries.Registries.ITEM, VCIds.id(name), item);
		VCRegistry.add(net.minecraft.core.registries.Registries.BLOCK, VCIds.id(name), block);
		return block;
	}

	private static BlockBehaviour.Properties stone(MapColor color, SoundType sound, float hardness, float resistance) {
		return BlockBehaviour.Properties.of().setId(pendingId).mapColor(color).sound(sound)
				.strength(hardness, resistance).requiresCorrectToolForDrops();
	}

	public static void register() {
		for (VCDimensions.Dim dim : VCDimensions.ALL) {
			String id = dim.id();
			MapColor baseColor = MapColor.COLOR_BLACK;
			switch (id) {
				case "verdant_hollow" -> baseColor = MapColor.GRASS;
				case "emberfall" -> baseColor = MapColor.COLOR_BLACK;
				case "frostmire" -> baseColor = MapColor.SNOW;
				case "crystal_spires" -> baseColor = MapColor.COLOR_PURPLE;
				case "mushroom_depths" -> baseColor = MapColor.COLOR_MAGENTA;
				case "skybound_isles" -> baseColor = MapColor.SNOW;
				case "sunken_abyss" -> baseColor = MapColor.COLOR_CYAN;
				case "clockwork_foundry" -> baseColor = MapColor.COLOR_ORANGE;
				case "voidscar" -> baseColor = MapColor.COLOR_BLACK;
				case "candy_chaos" -> baseColor = MapColor.COLOR_PINK;
				default -> {
				}
			}
			final MapColor color = baseColor;

			reg(id + "_base", () -> new Block(stone(color, SoundType.STONE, 1.6f, 6.0f)));
			reg(id + "_sub", () -> new Block(stone(color, SoundType.STONE, 1.2f, 4.0f)));
			reg(id + "_brick", () -> new Block(stone(color, SoundType.STONE, 2.0f, 6.0f)));
			reg(id + "_tile", () -> new Block(stone(color, SoundType.STONE, 2.0f, 6.0f)));
			reg(id + "_pillar", () -> new RotatedPillarBlock(stone(color, SoundType.STONE, 2.0f, 6.0f)));
			reg(id + "_plate", () -> new Block(stone(MapColor.METAL, SoundType.METAL, 2.4f, 8.0f)));
			reg(id + "_vent", () -> new Block(stone(MapColor.COLOR_GRAY, SoundType.METAL, 2.4f, 8.0f)));
			reg(id + "_glow", () -> new VCGlowBlock(stone(color, SoundType.GLASS, 0.4f, 1.0f).lightLevel(s -> 13)));
			reg(id + "_ore", () -> new Block(stone(color, SoundType.STONE, 3.0f, 9.0f)));
			reg(id + "_crystal_block", () -> new VCGlowBlock(
					stone(color, SoundType.GLASS, 1.4f, 3.0f).lightLevel(s -> 9)));
			reg(id + "_crystal_cluster", () -> new VCClusterBlock(
					stone(color, SoundType.GLASS, 0.8f, 2.0f).noCollision().lightLevel(s -> 11)));
			reg(id + "_grass_top", () -> new Block(stone(color, SoundType.GRASS, 0.8f, 2.0f)));
			reg(id + "_path", () -> new Block(stone(color, SoundType.GRASS, 0.9f, 2.0f)));
			reg(id + "_portal", () -> new VCPortalBlock(dim,
					stone(color, SoundType.GLASS, 4.0f, 12.0f).noCollision().lightLevel(s -> 15)));
		}

		reg("vibe_ore", () -> new Block(stone(MapColor.COLOR_CYAN, SoundType.STONE, 3.4f, 10.0f)));
		reg("vibe_block", () -> new Block(stone(MapColor.COLOR_CYAN, SoundType.METAL, 3.0f, 12.0f)));
		reg("rift_ore", () -> new Block(stone(MapColor.COLOR_PURPLE, SoundType.STONE, 3.4f, 10.0f)));
		reg("rift_block", () -> new VCGlowBlock(
				stone(MapColor.COLOR_PURPLE, SoundType.STONE, 2.6f, 8.0f).lightLevel(s -> 6)));
		reg("blood_ore", () -> new Block(stone(MapColor.COLOR_RED, SoundType.STONE, 3.2f, 9.0f)));
		reg("blight_block", () -> new Block(stone(MapColor.GRASS, SoundType.GRASS, 1.0f, 2.0f)));
		reg("void_ore", () -> new Block(stone(MapColor.COLOR_BLACK, SoundType.STONE, 3.6f, 12.0f)));
		reg("candy_block", () -> new Block(stone(MapColor.COLOR_PINK, SoundType.WOOL, 0.6f, 1.0f)));
		reg("chocolate_block", () -> new Block(stone(MapColor.COLOR_BROWN, SoundType.WOOL, 0.6f, 1.0f)));
		reg("brittle_block", () -> new Block(stone(MapColor.SAND, SoundType.SAND, 0.5f, 0.5f)));
		reg("marsh_block", () -> new Block(stone(MapColor.DIRT, SoundType.GRASS, 1.0f, 2.0f)));
		reg("ash_block", () -> new Block(stone(MapColor.COLOR_GRAY, SoundType.SAND, 0.9f, 2.0f)));
		reg("ember_glass", () -> new VCGlowBlock(
				stone(MapColor.COLOR_RED, SoundType.GLASS, 0.5f, 1.0f).lightLevel(s -> 8)));
		reg("frost_glass", () -> new VCGlowBlock(
				stone(MapColor.ICE, SoundType.GLASS, 0.5f, 1.0f).lightLevel(s -> 6)));
		reg("prism_glass", () -> new VCGlowBlock(
				stone(MapColor.COLOR_PURPLE, SoundType.GLASS, 0.5f, 1.0f).lightLevel(s -> 8)));
		reg("clock_glass", () -> new VCGlowBlock(
				stone(MapColor.COLOR_ORANGE, SoundType.GLASS, 0.5f, 1.0f).lightLevel(s -> 8)));
		reg("spore_block", () -> new Block(stone(MapColor.COLOR_MAGENTA, SoundType.FUNGUS, 1.0f, 2.0f)));
		reg("coral_block_vc", () -> new Block(stone(MapColor.COLOR_CYAN, SoundType.CORAL_BLOCK, 1.2f, 3.0f)));
		reg("cloud_block", () -> new Block(stone(MapColor.SNOW, SoundType.WOOL, 0.3f, 0.3f).noCollision()));
		reg("gear_block", () -> new Block(stone(MapColor.METAL, SoundType.METAL, 2.6f, 9.0f)));
		reg("brick_vc", () -> new Block(stone(MapColor.COLOR_RED, SoundType.STONE, 2.0f, 6.0f)));
		reg("planks_vc", () -> new Block(stone(MapColor.WOOD, SoundType.WOOD, 1.4f, 3.0f)));
		reg("log_vc", () -> new RotatedPillarBlock(stone(MapColor.WOOD, SoundType.WOOD, 1.8f, 4.0f)));
		reg("leaves_vc", () -> new Block(stone(MapColor.PLANT, SoundType.GRASS, 0.4f, 0.6f)));
		reg("glowcap", () -> new VCClusterBlock(
				stone(MapColor.COLOR_MAGENTA, SoundType.FUNGUS, 0.4f, 1.0f).noCollision().lightLevel(s -> 12)));
		reg("mycelium_vc", () -> new Block(stone(MapColor.COLOR_MAGENTA, SoundType.FUNGUS, 1.0f, 2.0f)));
		reg("packed_snow_vc", () -> new Block(stone(MapColor.SNOW, SoundType.SNOW, 0.6f, 1.0f)));
		reg("obsidian_vc", () -> new Block(stone(MapColor.COLOR_BLACK, SoundType.STONE, 6.0f, 20.0f)));
		reg("magma_vc", () -> new VCGlowBlock(
				stone(MapColor.COLOR_RED, SoundType.STONE, 1.2f, 3.0f).lightLevel(s -> 10)));
		reg("soul_sand_vc", () -> new Block(stone(MapColor.COLOR_BROWN, SoundType.SOUL_SAND, 0.8f, 2.0f)));
		reg("purpur_vc", () -> new Block(stone(MapColor.COLOR_PURPLE, SoundType.STONE, 1.6f, 4.0f)));
		reg("prismarine_vc", () -> new Block(stone(MapColor.COLOR_CYAN, SoundType.STONE, 1.6f, 4.0f)));
		reg("quartz_vc", () -> new Block(stone(MapColor.QUARTZ, SoundType.STONE, 1.0f, 2.0f)));
		reg("basalt_vc", () -> new RotatedPillarBlock(stone(MapColor.COLOR_BLACK, SoundType.BASALT, 1.6f, 4.0f)));
		reg("deepslate_vc", () -> new RotatedPillarBlock(stone(MapColor.COLOR_GRAY, SoundType.DEEPSLATE, 2.4f, 6.0f)));
		reg("tuff_vc", () -> new Block(stone(MapColor.COLOR_GRAY, SoundType.TUFF, 1.8f, 4.0f)));
		reg("dripstone_vc", () -> new Block(stone(MapColor.COLOR_BROWN, SoundType.DRIPSTONE_BLOCK, 1.4f, 3.0f)));
		reg("amethyst_vc", () -> new VCGlowBlock(
				stone(MapColor.COLOR_PURPLE, SoundType.AMETHYST, 1.2f, 2.0f).lightLevel(s -> 7)));
		reg("copper_vc", () -> new Block(stone(MapColor.COLOR_ORANGE, SoundType.COPPER, 2.0f, 5.0f)));
		reg("iron_vc", () -> new Block(stone(MapColor.METAL, SoundType.METAL, 2.4f, 7.0f)));
		reg("gold_vc", () -> new Block(stone(MapColor.GOLD, SoundType.METAL, 2.2f, 6.0f)));
		reg("diamond_vc", () -> new Block(stone(MapColor.COLOR_CYAN, SoundType.METAL, 2.6f, 8.0f)));
		reg("emerald_vc", () -> new Block(stone(MapColor.EMERALD, SoundType.METAL, 2.6f, 8.0f)));
		reg("lapis_vc", () -> new Block(stone(MapColor.LAPIS, SoundType.STONE, 2.0f, 5.0f)));
		reg("redstone_vc", () -> new VCGlowBlock(
				stone(MapColor.COLOR_RED, SoundType.STONE, 1.8f, 4.0f).lightLevel(s -> 6)));
	}

	public static void registerTo(Registry<Block> registry) {
		for (Map.Entry<String, Block> entry : BLOCKS.entrySet()) {
			Registry.register(registry, VCIds.id(entry.getKey()), entry.getValue());
		}
	}
}