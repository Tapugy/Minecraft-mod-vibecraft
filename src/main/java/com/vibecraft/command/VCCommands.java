package com.vibecraft.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import com.vibecraft.VCDimensions;
import com.vibecraft.event.BleedManager;

/** All VibeCraft commands live under {@code /vibecraft}. */
public final class VCCommands {
	private VCCommands() {
	}

	private static final SuggestionProvider<CommandSourceStack> DIM_SUGGESTIONS =
			(ctx, builder) -> SharedSuggestionProvider.suggest(
					VCDimensions.ALL.stream().map(VCDimensions.Dim::id), builder);

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("vibecraft")
				.then(Commands.literal("bleed")
						.then(Commands.literal("start").executes(ctx -> startBleed(ctx.getSource())))
						.then(Commands.literal("stop").executes(ctx -> stopBleed(ctx.getSource())))
						.then(Commands.literal("status").executes(ctx -> statusBleed(ctx.getSource())))
						.then(Commands.literal("cooldown")
								.then(Commands.argument("ticks", IntegerArgumentType.integer(200, 100000))
										.executes(ctx -> setCooldown(ctx.getSource(),
												IntegerArgumentType.getInteger(ctx, "ticks"))))))
				.then(Commands.literal("goto")
						.then(Commands.argument("dimension", StringArgumentType.word())
								.suggests(DIM_SUGGESTIONS)
								.executes(ctx -> gotoDimension(ctx.getSource(),
										StringArgumentType.getString(ctx, "dimension")))))
				.then(Commands.literal("rifts").executes(ctx -> listRifts(ctx.getSource())))
				.then(Commands.literal("help").executes(ctx -> help(ctx.getSource())));

		dispatcher.register(root);
	}

	private static int startBleed(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer player = source.getPlayerOrException();
		ServerLevel level = player.level();
		BlockPos pos = player.blockPosition().offset(6, 0, 6);
		BlockPos surface = pos;
		for (int i = 0; i < 16; i++) {
			int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
					surface.getX(), surface.getZ());
			if (level.getBlockState(new BlockPos(surface.getX(), y - 1, surface.getZ())).isSolidRender()) {
				surface = new BlockPos(surface.getX(), y, surface.getZ());
				break;
			}
			surface = surface.offset(2, 0, 2);
		}
		VCDimensions.Dim dim = VCDimensions.ALL.get(level.getRandom().nextInt(VCDimensions.ALL.size()));
		BleedManager.spawnRift(level, surface, dim, true);
		source.sendSuccess(() -> Component.translatable("commands.vibecraft.bleed.start"), true);
		return 1;
	}

	private static int stopBleed(CommandSourceStack source) {
		BleedManager.setEnabled(false);
		BleedManager.setEnabled(true);
		source.sendSuccess(() -> Component.translatable("commands.vibecraft.bleed.stop"), true);
		return 1;
	}

	private static int statusBleed(CommandSourceStack source) {
		int active = BleedManager.activeCount();
		int next = BleedManager.ticksUntilNext();
		source.sendSuccess(() -> Component.translatable("commands.vibecraft.bleed.status", active, next), false);
		return 1;
	}

	private static int setCooldown(CommandSourceStack source, int ticks) {
		BleedManager.setCooldown(ticks);
		source.sendSuccess(() -> Component.literal("Rift cooldown set to " + ticks + " ticks"), true);
		return 1;
	}

	private static int gotoDimension(CommandSourceStack source, String id) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer player = source.getPlayerOrException();
		VCDimensions.Dim dim = VCDimensions.byId(id);
		if (dim == null) {
			source.sendFailure(Component.translatable("commands.vibecraft.goto.fail", id));
			return 0;
		}
		net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> key =
				net.minecraft.resources.ResourceKey.create(
						net.minecraft.core.registries.Registries.DIMENSION, dim.dimensionId());
		ServerLevel target = player.level().getServer().getLevel(key);
		if (target == null) {
			source.sendFailure(Component.translatable("commands.vibecraft.goto.fail", id));
			return 0;
		}
		BlockPos spawn = target.getRespawnData().globalPos().pos();
		player.connection.teleport(spawn.getX() + 0.5, spawn.getY() + 1.0, spawn.getZ() + 0.5,
				player.getYRot(), player.getXRot());
		source.sendSuccess(() -> Component.translatable("commands.vibecraft.goto", dim.name()), true);
		return 1;
	}

	private static int listRifts(CommandSourceStack source) {
		if (BleedManager.rifts().isEmpty()) {
			source.sendSuccess(() -> Component.literal("No active rifts."), false);
			return 1;
		}
		for (BleedManager.Rift rift : BleedManager.rifts()) {
			source.sendSuccess(() -> Component.literal(rift.dim().name() + " at "
					+ rift.origin().getX() + ", " + rift.origin().getY() + ", " + rift.origin().getZ()
					+ " (" + (rift.lifetime() - rift.age()) + " ticks left)"), false);
		}
		return 1;
	}

	private static int help(CommandSourceStack source) {
		source.sendSuccess(() -> Component.literal(
				"/vibecraft bleed start|stop|status|cooldown <ticks>\n"
				+ "/vibecraft goto <dimension>\n"
				+ "/vibecraft rifts"), false);
		return 1;
	}
}