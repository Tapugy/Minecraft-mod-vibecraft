package com.vibecraft;

import java.util.List;

import net.minecraft.resources.Identifier;

/**
 * Static description of the ten VibeCraft dimensions. Everything that needs to
 * know about a dimension (blocks, mobs, colours, portal items) reads from here so
 * the content stays consistent between worldgen JSON, lang keys and code.
 */
public final class VCDimensions {
	public record Dim(
			String id,
			String name,
			String baseBlock,
			String subBlock,
			String grassBlock,
			String pathBlock,
			String oreBlock,
			String crystalBlock,
			String clusterBlock,
			String glowBlock,
			String portalBlock,
			String monster,
			String passive,
			String boss,
			String gem,
			String ingot,
			String dust,
			String orb,
			String food,
			String meat,
			String sword,
			String pickaxe,
			String axe,
			String shovel,
			String key,
			int crystalColor,
			int lightColor,
			int fogColor,
			int skyColor,
			int waterColor,
			boolean skylight,
			boolean ceiling,
			boolean ultrawarm,
			int seaLevel,
			int danger) {
		public Identifier dimensionId() {
			return VCIds.id(id);
		}

		public Identifier biomeId() {
			return VCIds.id(id);
		}

		public String translationKey() {
			return "dimension.vibecraft." + id;
		}
	}

	private VCDimensions() {
	}

	public static final List<Dim> ALL = List.of(
			new Dim("verdant_hollow", "Verdant Hollow",
					"verdant_hollow_base", "verdant_hollow_sub", "verdant_hollow_grass_top",
					"verdant_hollow_path", "verdant_hollow_ore", "verdant_hollow_crystal_block",
					"verdant_hollow_crystal_cluster", "verdant_hollow_glow", "verdant_hollow_portal",
					"mossling", "sproutling", "hollow_warden",
					"verdant_hollow_gem", "verdant_hollow_ingot", "verdant_hollow_dust",
					"verdant_hollow_orb", "verdant_hollow_food", "verdant_hollow_meat",
					"verdant_hollow_sword", "verdant_hollow_pickaxe", "verdant_hollow_axe",
					"verdant_hollow_shovel", "verdant_hollow_portal_key",
					0x3BE07A, 0x9BE86B, 0x24462C, 0x2E5B3A, 0x2E7D6B,
					true, false, false, 40, 1),
			new Dim("emberfall", "Emberfall",
					"emberfall_base", "emberfall_sub", "emberfall_grass_top",
					"emberfall_path", "emberfall_ore", "emberfall_crystal_block",
					"emberfall_crystal_cluster", "emberfall_glow", "emberfall_portal",
					"cinder_hound", "ash_ram", "ember_tyrant",
					"emberfall_gem", "emberfall_ingot", "emberfall_dust",
					"emberfall_orb", "emberfall_food", "emberfall_meat",
					"emberfall_sword", "emberfall_pickaxe", "emberfall_axe",
					"emberfall_shovel", "emberfall_portal_key",
					0xFF7A1E, 0xFFB347, 0x3A0D05, 0x2A0B06, 0xFF5A1E,
					false, false, true, 12, 3),
			new Dim("frostmire", "Frostmire",
					"frostmire_base", "frostmire_sub", "frostmire_grass_top",
					"frostmire_path", "frostmire_ore", "frostmire_crystal_block",
					"frostmire_crystal_cluster", "frostmire_glow", "frostmire_portal",
					"frost_warg", "snow_hare", "rime_colossus",
					"frostmire_gem", "frostmire_ingot", "frostmire_dust",
					"frostmire_orb", "frostmire_food", "frostmire_meat",
					"frostmire_sword", "frostmire_pickaxe", "frostmire_axe",
					"frostmire_shovel", "frostmire_portal_key",
					0x7FE3FF, 0xE8FBFF, 0xBEE6F2, 0x9FD4E8, 0x3E7FA8,
					true, false, false, 48, 2),
			new Dim("crystal_spires", "Crystal Spires",
					"crystal_spires_base", "crystal_spires_sub", "crystal_spires_grass_top",
					"crystal_spires_path", "crystal_spires_ore", "crystal_spires_crystal_block",
					"crystal_spires_crystal_cluster", "crystal_spires_glow", "crystal_spires_portal",
					"shardling", "prism_moth", "prism_matriarch",
					"crystal_spires_gem", "crystal_spires_ingot", "crystal_spires_dust",
					"crystal_spires_orb", "crystal_spires_food", "crystal_spires_meat",
					"crystal_spires_sword", "crystal_spires_pickaxe", "crystal_spires_axe",
					"crystal_spires_shovel", "crystal_spires_portal_key",
					0xB57BFF, 0xD9B8FF, 0x2A1A55, 0x1B1038, 0x8F5BFF,
					false, false, false, 20, 2),
			new Dim("mushroom_depths", "Mushroom Depths",
					"mushroom_depths_base", "mushroom_depths_sub", "mushroom_depths_grass_top",
					"mushroom_depths_path", "mushroom_depths_ore", "mushroom_depths_crystal_block",
					"mushroom_depths_crystal_cluster", "mushroom_depths_glow", "mushroom_depths_portal",
					"sporeling", "cap_hopper", "myconid_king",
					"mushroom_depths_gem", "mushroom_depths_ingot", "mushroom_depths_dust",
					"mushroom_depths_orb", "mushroom_depths_food", "mushroom_depths_meat",
					"mushroom_depths_sword", "mushroom_depths_pickaxe", "mushroom_depths_axe",
					"mushroom_depths_shovel", "mushroom_depths_portal_key",
					0xFF4B8F, 0xFF8FC0, 0x1E1030, 0x120A1C, 0x4B2E6B,
					false, true, false, 8, 2),
			new Dim("skybound_isles", "Skybound Isles",
					"skybound_isles_base", "skybound_isles_sub", "skybound_isles_grass_top",
					"skybound_isles_path", "skybound_isles_ore", "skybound_isles_crystal_block",
					"skybound_isles_crystal_cluster", "skybound_isles_glow", "skybound_isles_portal",
					"gale_hawk", "cloud_puff", "tempest_roc",
					"skybound_isles_gem", "skybound_isles_ingot", "skybound_isles_dust",
					"skybound_isles_orb", "skybound_isles_food", "skybound_isles_meat",
					"skybound_isles_sword", "skybound_isles_pickaxe", "skybound_isles_axe",
					"skybound_isles_shovel", "skybound_isles_portal_key",
					0x8FE8FF, 0xFFFFFF, 0xD8ECFF, 0x8FC7F0, 0x6BC7E8,
					true, false, false, 60, 1),
			new Dim("sunken_abyss", "Sunken Abyss",
					"sunken_abyss_base", "sunken_abyss_sub", "sunken_abyss_grass_top",
					"sunken_abyss_path", "sunken_abyss_ore", "sunken_abyss_crystal_block",
					"sunken_abyss_crystal_cluster", "sunken_abyss_glow", "sunken_abyss_portal",
					"drowned_reaver", "reef_glider", "abyssal_leviathan",
					"sunken_abyss_gem", "sunken_abyss_ingot", "sunken_abyss_dust",
					"sunken_abyss_orb", "sunken_abyss_food", "sunken_abyss_meat",
					"sunken_abyss_sword", "sunken_abyss_pickaxe", "sunken_abyss_axe",
					"sunken_abyss_shovel", "sunken_abyss_portal_key",
					0x2EE8C8, 0x6BE8D8, 0x032A3A, 0x02141F, 0x0E6E8F,
					false, true, false, 96, 3),
			new Dim("clockwork_foundry", "Clockwork Foundry",
					"clockwork_foundry_base", "clockwork_foundry_sub", "clockwork_foundry_grass_top",
					"clockwork_foundry_path", "clockwork_foundry_ore", "clockwork_foundry_crystal_block",
					"clockwork_foundry_crystal_cluster", "clockwork_foundry_glow", "clockwork_foundry_portal",
					"gearling", "bolt_beetle", "foreman_prime",
					"clockwork_foundry_gem", "clockwork_foundry_ingot", "clockwork_foundry_dust",
					"clockwork_foundry_orb", "clockwork_foundry_food", "clockwork_foundry_meat",
					"clockwork_foundry_sword", "clockwork_foundry_pickaxe", "clockwork_foundry_axe",
					"clockwork_foundry_shovel", "clockwork_foundry_portal_key",
					0xFFB84B, 0xFFD88F, 0x3A2E20, 0x2B2118, 0xD88F1E,
					false, false, false, 24, 2),
			new Dim("voidscar", "Voidscar",
					"voidscar_base", "voidscar_sub", "voidscar_grass_top",
					"voidscar_path", "voidscar_ore", "voidscar_crystal_block",
					"voidscar_crystal_cluster", "voidscar_glow", "voidscar_portal",
					"void_reaper", "null_wisp", "the_unmade",
					"voidscar_gem", "voidscar_ingot", "voidscar_dust",
					"voidscar_orb", "voidscar_food", "voidscar_meat",
					"voidscar_sword", "voidscar_pickaxe", "voidscar_axe",
					"voidscar_shovel", "voidscar_portal_key",
					0x9B4BFF, 0xB57BFF, 0x0A0212, 0x05010A, 0x6B2E8F,
					false, true, false, 0, 4),
			new Dim("candy_chaos", "Candy Chaos",
					"candy_chaos_base", "candy_chaos_sub", "candy_chaos_grass_top",
					"candy_chaos_path", "candy_chaos_ore", "candy_chaos_crystal_block",
					"candy_chaos_crystal_cluster", "candy_chaos_glow", "candy_chaos_portal",
					"gingerbread_raider", "gummy_bear", "sugar_overlord",
					"candy_chaos_gem", "candy_chaos_ingot", "candy_chaos_dust",
					"candy_chaos_orb", "candy_chaos_food", "candy_chaos_meat",
					"candy_chaos_sword", "candy_chaos_pickaxe", "candy_chaos_axe",
					"candy_chaos_shovel", "candy_chaos_portal_key",
					0xFF4BA8, 0xFFE8F4, 0xFFD8EC, 0xFFB8D8, 0x8FE8FF,
					true, false, false, 56, 1)
	);

	public static Dim byId(String id) {
		for (Dim dim : ALL) {
			if (dim.id().equals(id)) {
				return dim;
			}
		}
		return null;
	}

	public static Dim byDimension(Identifier id) {
		return byId(id.getPath());
	}
}