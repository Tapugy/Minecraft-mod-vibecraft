package com.vibecraft.event;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import com.vibecraft.VCDimensions;
import com.vibecraft.VCItems;

/**
 * Gameplay tweaks that make VibeCraft feel like a pack rather than a worldgen mod:
 * heart containers raise max health, dimension food grants short buffs, and bosses
 * drop crafting materials.
 */
public final class Mechanics {
	private static final Set<UUID> CONSUMED = new HashSet<>();
	private static final Identifier HEALTH_ID =
			Identifier.fromNamespaceAndPath("vibecraft", "heart_container");

	private Mechanics() {
	}

	public static void register() {
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK
				.register(Mechanics::tick);
	}

	private static void tick(net.minecraft.server.MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			heartContainer(player);
			dimensionFood(player);
		}
	}

	/** Consumes a heart container and permanently raises max health. */
	private static void heartContainer(ServerPlayer player) {
		Inventory inv = player.getInventory();
		int slot = -1;
		for (int i = 0; i < inv.getContainerSize(); i++) {
			if (inv.getItem(i).is(VCItems.get("heart_container"))) {
				slot = i;
				break;
			}
		}
		if (slot < 0) {
			CONSUMED.remove(player.getUUID());
			return;
		}
		if (CONSUMED.contains(player.getUUID())) {
			return;
		}
		CONSUMED.add(player.getUUID());
		inv.removeItem(slot, 1);
		AttributeInstance max = player.getAttribute(Attributes.MAX_HEALTH);
		if (max == null) {
			return;
		}
		if (!max.hasModifier(HEALTH_ID)) {
			max.addPermanentModifier(new AttributeModifier(HEALTH_ID, 4.0,
					AttributeModifier.Operation.ADD_VALUE));
		}
		player.sendSystemMessage(Component.translatable("vibecraft.heart.gained"), false);
	}

	/** Eating a dimension fruit gives a short, dimension-flavoured buff. */
	private static void dimensionFood(ServerPlayer player) {
		if (player.getFoodData().getFoodLevel() > 18) {
			return;
		}
		ItemStack offhand = player.getOffhandItem();
		if (offhand.isEmpty()) {
			return;
		}
		for (VCDimensions.Dim dim : VCDimensions.ALL) {
			if (!offhand.is(VCItems.get(dim.id() + "_food"))) {
				continue;
			}
			switch (dim.id()) {
				case "verdant_hollow" -> player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
						net.minecraft.world.effect.MobEffects.REGENERATION, 200, 0));
				case "emberfall" -> player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
						net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 300, 0));
				case "frostmire" -> player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
						net.minecraft.world.effect.MobEffects.SPEED, 300, 0));
				case "crystal_spires" -> player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
						net.minecraft.world.effect.MobEffects.LUCK, 300, 0));
				case "mushroom_depths" -> player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
						net.minecraft.world.effect.MobEffects.NIGHT_VISION, 400, 0));
				case "skybound_isles" -> player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
						net.minecraft.world.effect.MobEffects.SLOW_FALLING, 400, 0));
				case "sunken_abyss" -> player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
						net.minecraft.world.effect.MobEffects.WATER_BREATHING, 400, 0));
				case "clockwork_foundry" -> player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
						net.minecraft.world.effect.MobEffects.HASTE, 300, 0));
				case "voidscar" -> player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
						net.minecraft.world.effect.MobEffects.INVISIBILITY, 200, 0));
				case "candy_chaos" -> player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
						net.minecraft.world.effect.MobEffects.ABSORPTION, 300, 0));
				default -> {
				}
			}
			return;
		}
	}

	/** Attribute helper used by the commands. */
	public static AttributeInstance attribute(ServerPlayer player,
			net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute) {
		return player.getAttribute(attribute);
	}
}