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
 * Minimal deferred registry helper. VibeCraft builds its content in a fixed order and
 * registers it once, from {@link VibeCraft#onInitialize()}.
 */
public final class VCRegistry {
	private record Slot(ResourceKey<? extends Registry<?>> registry, Identifier id) {
	}

	private record Entry<T>(ResourceKey<? extends Registry<T>> registry, Identifier id, T value) {
	}

	private static final Map<Slot, Entry<?>> ENTRIES = new LinkedHashMap<>();

	private VCRegistry() {
	}

	public static <T> ResourceKey<T> key(ResourceKey<? extends Registry<T>> registry, String path) {
		return ResourceKey.create(registry, VCIds.id(path));
	}

	public static <T> void add(ResourceKey<? extends Registry<T>> registry, Identifier id, T value) {
		ENTRIES.put(new Slot(registry, id), new Entry<>(registry, id, value));
	}

	@SuppressWarnings("unchecked")
	public static <T> Registry<T> registry(ResourceKey<? extends Registry<T>> key) {
		Registry<T> registry = (Registry<T>) BuiltInRegistries.REGISTRY.getValue(key.identifier());
		if (registry == null) {
			throw new IllegalStateException("Unknown registry " + key.identifier());
		}
		return registry;
	}

	@SuppressWarnings("unchecked")
	public static void registerAll() {
		for (Entry<?> entry : ENTRIES.values()) {
			Registry<Object> registry = (Registry<Object>) registry(entry.registry);
			Registry.register(registry, entry.id, entry.value);
		}
		ENTRIES.clear();
	}

	/** Test helper: how many entries are queued. */
	public static int pending() {
		return ENTRIES.size();
	}

	/** Unused list view kept for debugging. */
	public static List<Identifier> ids() {
		List<Identifier> out = new ArrayList<>();
		for (Entry<?> entry : ENTRIES.values()) {
			out.add(entry.id);
		}
		return out;
	}
}