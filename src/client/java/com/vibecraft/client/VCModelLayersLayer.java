package com.vibecraft.client;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.Identifier;

/** Model layer locations for the VibeCraft mobs. */
public final class VCModelLayersLayer {
	private VCModelLayersLayer() {
	}

	public static final ModelLayerLocation MONSTER =
			new ModelLayerLocation(Identifier.fromNamespaceAndPath("vibecraft", "monster"), "main");
	public static final ModelLayerLocation PASSIVE =
			new ModelLayerLocation(Identifier.fromNamespaceAndPath("vibecraft", "passive"), "main");
	public static final ModelLayerLocation BOSS =
			new ModelLayerLocation(Identifier.fromNamespaceAndPath("vibecraft", "boss"), "main");
}