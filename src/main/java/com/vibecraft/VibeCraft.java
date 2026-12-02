package com.vibecraft;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import com.vibecraft.command.VCCommands;
import com.vibecraft.event.BleedManager;
import com.vibecraft.event.Mechanics;

public class VibeCraft implements ModInitializer {
	public static final String MOD_ID = "vibecraft";
	public static final Logger LOGGER = LoggerFactory.getLogger("VibeCraft");

	@Override
	public void onInitialize() {
		long start = System.currentTimeMillis();

		VCBlocks.register();
		VCItems.register();
		VCEntities.register();
		VCRegistry.registerAll();

		Mechanics.register();
		BleedManager.register();

		CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) ->
				VCCommands.register(dispatcher));
		ServerTickEvents.END_SERVER_TICK.register(server -> BleedManager.tick(server));

		LOGGER.info("VibeCraft ready: {} dimensions, {} blocks, {} items, {} entities in {}ms",
				VCDimensions.ALL.size(), VCBlocks.all().size(), VCItems.all().size(),
				VCEntities.all().size(), System.currentTimeMillis() - start);
	}

	/** Shared accessor used by the client for lang keys. */
	public static String id(String path) {
		return MOD_ID + ":" + path;
	}
}