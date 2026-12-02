package com.vibecraft;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

/**
 * Tiny deferred-registration helper. VibeCraft registers everything from
 * {@link com.vibecraft.VibeCraft#onInitialize()} in a deterministic order.
 */
public final class RegistryHelper {
	private static final Map<ResourceKey<? extends Registry<?>>, List<Runnable>> PENDING = new LinkedHashMap<>();

	private RegistryHelper() {
	}

	public static <T> ResourceKey<T> key(ResourceKey<? extends Registry<T>> registry, String path) {
		return ResourceKey.create(registry, VCIds.id(path));
	}

	public static <T> void defer(ResourceKey<? extends Registry<T>> registry, T value, Identifier id) {
		PENDING.computeIfAbsent(registry, k -> new ArrayList<>())
				.add(() -> Registry.register((Registry<T>) BuiltInRegistries.REGISTRY.getValue(registry.identifier()), id, value));
	}

	@SuppressWarnings("unchecked")
	public static void flush() {
		for (Map.Entry<ResourceKey<? extends Registry<?>>, List<Runnable>> entry : PENDING.entrySet()) {
			Registry<?> registry = (Registry<?>) BuiltInRegistries.REGISTRY.getValue(entry.getKey().identifier());
			if (registry == null) {
				throw new IllegalStateException("Missing registry " + entry.getKey().identifier());
			}
			for (Runnable action : entry.getValue()) {
				action.run();
			}
		}
		PENDING.clear();
	}
}