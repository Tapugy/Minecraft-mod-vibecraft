package com.vibecraft;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.food.FoodProperties;

import com.vibecraft.item.VCKeyItem;

/** Every item in VibeCraft: gems, ingots, dust, orbs, food, tools and keys. */
public final class VCItems {
	private static final Map<String, Item> ITEMS = new LinkedHashMap<>();

	private VCItems() {
	}

	public static Item get(String name) {
		Item item = ITEMS.get(name);
		if (item == null) {
			throw new IllegalStateException("Unknown VibeCraft item " + name);
		}
		return item;
	}

	public static Map<String, Item> all() {
		return ITEMS;
	}

	public static ItemStack keyFor(VCDimensions.Dim dim) {
		return new ItemStack(get(dim.key()));
	}

	private static void reg(String name, Item item) {
		ITEMS.put(name, item);
		VCRegistry.add(Registries.ITEM, VCIds.id(name), item);
	}

	private static Item.Properties props() {
		return new Item.Properties().setId(VCRegistry.key(Registries.ITEM, "pending"));
	}

	private static Item.Properties props(String name) {
		return new Item.Properties().setId(VCRegistry.key(Registries.ITEM, name));
	}

	private static ToolMaterial material(VCDimensions.Dim dim, int durability, float speed, float damage) {
		ResourceKey<Item> repair = VCRegistry.key(Registries.ITEM, dim.ingot());
		return new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, durability, speed, damage, 14,
				net.minecraft.tags.ItemTags.DIAMOND_TOOL_MATERIALS);
	}

	public static void register() {
		for (VCDimensions.Dim dim : VCDimensions.ALL) {
			String id = dim.id();
			reg(id + "_gem", new Item(props(id + "_gem")));
			reg(id + "_ingot", new Item(props(id + "_ingot")));
			reg(id + "_dust", new Item(props(id + "_dust")));
			reg(id + "_orb", new Item(props(id + "_orb")));
			reg(id + "_food", new Item(props(id + "_food").food(new FoodProperties.Builder()
					.nutrition(6).saturationModifier(0.6f).alwaysEdible().build())));
			reg(id + "_meat", new Item(props(id + "_meat").food(new FoodProperties.Builder()
					.nutrition(4).saturationModifier(0.3f).build())));
			reg(id + "_portal_key", new VCKeyItem(dim, props(id + "_portal_key")));

			ToolMaterial mat = material(dim, 900, 8.0f, 2.5f);
			reg(id + "_sword", new Item(mat.applySwordProperties(props(id + "_sword"), 3.0f, -2.4f)));
			reg(id + "_pickaxe", new Item(mat.applyToolProperties(props(id + "_pickaxe"),
					BlockTags.MINEABLE_WITH_PICKAXE, 1.0f, -2.8f, 0.0f)));
			reg(id + "_axe", new Item(mat.applyToolProperties(props(id + "_axe"),
					BlockTags.MINEABLE_WITH_AXE, 2.0f, -2.9f, 0.0f)));
			reg(id + "_shovel", new Item(mat.applyToolProperties(props(id + "_shovel"),
					BlockTags.MINEABLE_WITH_SHOVEL, 0.5f, -3.0f, 0.0f)));
		}

		reg("vibe_ingot", new Item(props("vibe_ingot")));
		reg("vibe_dust", new Item(props("vibe_dust")));
		reg("rift_shard", new Item(props("rift_shard")));
		reg("blood_vial", new Item(props("blood_vial")));
		reg("blight_sample", new Item(props("blight_sample")));
		reg("void_dust", new Item(props("void_dust")));
		reg("candy_shard", new Item(props("candy_shard")));
		reg("chocolate_bar", new Item(props("chocolate_bar").food(new FoodProperties.Builder()
				.nutrition(5).saturationModifier(0.4f).build())));
		reg("gear", new Item(props("gear")));
		reg("compass_vc", new Item(props("compass_vc")));
		reg("totem_vc", new Item(props("totem_vc")));
		reg("heart_container", new Item(props("heart_container")));
	}
}