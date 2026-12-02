package com.vibecraft.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;

import com.vibecraft.VCDimensions;
import com.vibecraft.VCEntities;
import com.vibecraft.entity.VCBoss;
import com.vibecraft.entity.VCMonster;
import com.vibecraft.entity.VCPassive;
import com.vibecraft.client.model.VCModelLayers;
import com.vibecraft.client.render.VCBossRenderer;
import com.vibecraft.client.render.VCMonsterRenderer;
import com.vibecraft.client.render.VCPassiveRenderer;

import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;

public class VibeCraftClient implements ClientModInitializer {
	public static KeyMapping riftSenseKey;

	@Override
	public void onInitializeClient() {
		riftSenseKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.vibecraft.rift_sense", 82, KeyMapping.Category.MISC));

		ModelLayerRegistry.registerModelLayer(VCModelLayersLayer.MONSTER, VCModelLayers::humanoid);
		ModelLayerRegistry.registerModelLayer(VCModelLayersLayer.PASSIVE, VCModelLayers::humanoid);
		ModelLayerRegistry.registerModelLayer(VCModelLayersLayer.BOSS, VCModelLayers::humanoid);

		for (VCDimensions.Dim dim : VCDimensions.ALL) {
			EntityType<VCMonster> monster = VCEntities.mob(dim.monster());
			EntityType<VCPassive> passive = VCEntities.passive(dim.passive());
			EntityType<VCBoss> boss = VCEntities.mob(dim.boss());
			EntityRendererRegistry.register(monster, ctx -> new VCMonsterRenderer(ctx, dim));
			EntityRendererRegistry.register(passive, ctx -> new VCPassiveRenderer(ctx, dim));
			EntityRendererRegistry.register(boss, ctx -> new VCBossRenderer(ctx, dim));
		}

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (riftSenseKey != null && riftSenseKey.consumeClick() && client.player != null) {
				int count = com.vibecraft.event.BleedManager.activeCount();
				client.player.sendSystemMessage(Component.literal(count > 0
						? "VibeCraft: " + count + " rift(s) open" : "VibeCraft: no rifts detected"));
			}
		});
	}
}