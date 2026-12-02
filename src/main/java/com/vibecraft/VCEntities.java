package com.vibecraft;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.levelgen.Heightmap;

import com.vibecraft.entity.VCBoss;
import com.vibecraft.entity.VCMonster;
import com.vibecraft.entity.VCPassive;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;

/** Registers the three mobs that belong to each of the ten dimensions. */
public final class VCEntities {
	private static final Map<String, EntityType<?>> TYPES = new LinkedHashMap<>();

	private VCEntities() {
	}

	public static EntityType<?> get(String name) {
		EntityType<?> type = TYPES.get(name);
		if (type == null) {
			throw new IllegalStateException("Unknown VibeCraft entity " + name);
		}
		return type;
	}

	@SuppressWarnings("unchecked")
	public static <T extends net.minecraft.world.entity.Mob> EntityType<T> mob(String name) {
		return (EntityType<T>) get(name);
	}

	public static EntityType<VCPassive> passive(String name) {
		return (EntityType<VCPassive>) get(name);
	}

	public static Map<String, EntityType<?>> all() {
		return TYPES;
	}

	private static void spawnEgg(String name, EntityType<?> type, int primary, int secondary) {
		ResourceKey<Item> eggKey = VCRegistry.key(Registries.ITEM, name + "_spawn_egg");
		Item.Properties props = new Item.Properties().setId(eggKey)
				.component(net.minecraft.core.component.DataComponents.ENTITY_DATA,
						net.minecraft.world.item.component.TypedEntityData.of(type, new net.minecraft.nbt.CompoundTag()));
		VCRegistry.add(Registries.ITEM, VCIds.id(name + "_spawn_egg"), new SpawnEggItem(props));
	}

	private static <T extends net.minecraft.world.entity.Mob> EntityType<T> regMob(String name,
			EntityType.EntityFactory<T> factory, MobCategory category,
			Supplier<AttributeSupplier.Builder> attrs, float width, float height,
			net.minecraft.world.entity.SpawnPlacementType placement, Heightmap.Types heightmap,
			int eggPrimary, int eggSecondary) {
		ResourceKey<EntityType<?>> key = VCRegistry.key(Registries.ENTITY_TYPE, name);
		EntityType<T> type = FabricEntityType.Builder.createMob(factory, category, b -> b)
				.sized(width, height).clientTrackingRange(10).build(key);
		TYPES.put(name, type);
		VCRegistry.add(Registries.ENTITY_TYPE, VCIds.id(name), type);
		FabricDefaultAttributeRegistry.register(type, attrs.get());
		spawnEgg(name, type, eggPrimary, eggSecondary);
		return type;
	}

	public static void register() {
		for (VCDimensions.Dim dim : VCDimensions.ALL) {
			String id = dim.id();
			regMob(dim.monster(),
					(type, level) -> new VCMonster(com.vibecraft.VCEntities.<VCMonster>mob(typeToString(type)), level),
					MobCategory.MONSTER, VCMonster::attributes, 0.9f, 1.9f,
					SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
					dim.crystalColor(), dim.lightColor());

			regMob(dim.boss(),
					(type, level) -> new VCBoss(com.vibecraft.VCEntities.<VCBoss>mob(typeToString(type)), level, 1),
					MobCategory.MONSTER, VCBoss::attributes, 1.5f, 3.2f,
					SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
					dim.crystalColor(), 0x1A1A1A);

			EntityType<VCPassive> passiveType = regMob(dim.passive(),
					(type, level) -> new VCPassive(com.vibecraft.VCEntities.passive(typeToString(type)), level),
					MobCategory.CREATURE, VCPassive::attributes, 0.8f, 1.4f,
					SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
					dim.lightColor(), 0x2E7A3A);
			VCPassive.setTempt(passiveType, Ingredient.of(VCItems.get(id + "_food")));
		}
	}

	private static String typeToString(EntityType<?> type) {
		String s = type.toString();
		int idx = s.indexOf(':');
		return idx >= 0 ? s.substring(idx + 1) : s;
	}

	/** Bosses never spawn naturally; they are summoned by the rift events. */
	public static boolean isBoss(EntityType<?> type) {
		for (VCDimensions.Dim dim : VCDimensions.ALL) {
			if (type == get(dim.boss())) {
				return true;
			}
		}
		return false;
	}
}