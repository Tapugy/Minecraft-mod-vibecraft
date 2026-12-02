package com.vibecraft;

import net.minecraft.resources.Identifier;

public final class VCIds {
	public static final String MOD_ID = "vibecraft";

	private VCIds() {
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	public static Identifier vanilla(String path) {
		return Identifier.withDefaultNamespace(path);
	}
}