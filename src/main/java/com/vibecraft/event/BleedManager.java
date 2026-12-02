package com.vibecraft.event;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import com.vibecraft.VCBlocks;
import com.vibecraft.VCDimensions;
import com.vibecraft.VCEntities;

/**
 * Dimensional bleed: the barrier between worlds thins and pieces of the ten
 * dimensions leak into the Overworld. This is the mod's signature feature and the
 * main source of replayability, because the rifts are random and escalate.
 */
public final class BleedManager {
	private static final List<Rift> RIFTS = new ArrayList<>();
	private static int cooldown = 2400;
	private static int tickCounter;
	private static boolean enabled = true;

	private BleedManager() {
	}

	public record Rift(VCDimensions.Dim dim, ServerLevel level, BlockPos origin, int age, int lifetime,
			List<UUID> mobs) {
	}

	public static void register() {
	}

	public static boolean isEnabled() {
		return enabled;
	}

	public static void setEnabled(boolean value) {
		enabled = value;
		if (!value) {
			clear();
		}
	}

	public static int cooldownTicks() {
		return cooldown;
	}

	public static void setCooldown(int ticks) {
		cooldown = Math.max(200, ticks);
	}

	public static List<Rift> rifts() {
		return RIFTS;
	}

	public static void clear() {
		for (Rift rift : new ArrayList<>(RIFTS)) {
			removeRift(rift, false);
		}
		RIFTS.clear();
	}

	public static void tick(net.minecraft.server.MinecraftServer server) {
		if (!enabled) {
			return;
		}
		tickCounter++;
		ageRifts(server);
		if (tickCounter >= cooldown) {
			tickCounter = 0;
			trySpawn(server);
		}
	}

	private static void ageRifts(net.minecraft.server.MinecraftServer server) {
		for (int i = RIFTS.size() - 1; i >= 0; i--) {
			Rift rift = RIFTS.get(i);
			if (rift.age() >= rift.lifetime()) {
				RIFTS.remove(i);
				removeRift(rift, true);
				continue;
			}
			RIFTS.set(i, new Rift(rift.dim(), rift.level(), rift.origin(), rift.age() + 1,
					rift.lifetime(), rift.mobs()));
			if (rift.age() % 20 == 0) {
				ambient(server, rift);
			}
		}
	}

	private static void ambient(net.minecraft.server.MinecraftServer server, Rift rift) {
		ServerLevel level = rift.level();
		RandomSource random = level.getRandom();
		BlockPos origin = rift.origin();
		for (int i = 0; i < 6; i++) {
			BlockPos p = origin.offset(random.nextInt(9) - 4, random.nextInt(5), random.nextInt(9) - 4);
			level.sendParticles(net.minecraft.core.particles.ParticleTypes.PORTAL,
					p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 4, 0.4, 0.6, 0.4, 0.02);
		}
		if (rift.age() % 100 == 0) {
			level.playSound(null, origin, SoundEvents.PORTAL_TRIGGER, SoundSource.AMBIENT, 0.6f, 0.7f);
		}
	}

	private static void trySpawn(net.minecraft.server.MinecraftServer server) {
		ServerLevel overworld = server.overworld();
		List<ServerPlayer> players = overworld.players();
		if (players.isEmpty()) {
			return;
		}
		ServerPlayer target = players.get(overworld.getRandom().nextInt(players.size()));
		if (target.isCreative() || target.isSpectator()) {
			return;
		}
		BlockPos base = target.blockPosition().offset(
				overworld.getRandom().nextInt(41) - 20, 0, overworld.getRandom().nextInt(41) - 20);
		base = findSurface(overworld, base);
		if (base == null) {
			return;
		}
		VCDimensions.Dim dim = VCDimensions.ALL.get(overworld.getRandom().nextInt(VCDimensions.ALL.size()));
		spawnRift(overworld, base, dim, true);
	}

	private static BlockPos findSurface(ServerLevel level, BlockPos pos) {
		BlockPos.MutableBlockPos cursor = pos.mutable();
		for (int i = 0; i < 12; i++) {
			int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
					cursor.getX(), cursor.getZ());
			if (y > level.getMinY() && y < level.getMaxY() - 6) {
				BlockPos ground = new BlockPos(cursor.getX(), y - 1, cursor.getZ());
				BlockState state = level.getBlockState(ground);
				if (state.isSolidRender() && level.getBlockState(ground.above()).isAir()) {
					return ground.above();
				}
			}
			cursor.move(4, 0, 3);
		}
		return null;
	}

	/** Public entry point used by the command and the ambient tick. */
	public static Rift spawnRift(ServerLevel level, BlockPos origin, VCDimensions.Dim dim, boolean announce) {
		RandomSource random = level.getRandom();
		BlockState base = VCBlocks.base(dim.id()).defaultBlockState();
		BlockState sub = VCBlocks.sub(dim.id()).defaultBlockState();
		BlockState glow = VCBlocks.glow(dim.id()).defaultBlockState();
		BlockState crystal = VCBlocks.crystal(dim.id()).defaultBlockState();
		BlockState ore = VCBlocks.ore(dim.id()).defaultBlockState();
		BlockState path = VCBlocks.path(dim.id()).defaultBlockState();

		int radius = 3;
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				double d = Math.sqrt(dx * dx + dz * dz);
				if (d > radius) {
					continue;
				}
				int height = (int) Math.max(1, 3 - d * 0.6) + random.nextInt(2);
				for (int dy = -1; dy <= height; dy++) {
					BlockPos p = origin.offset(dx, dy, dz);
					if (!level.isInsideBuildHeight(p)) {
						continue;
					}
					BlockState existing = level.getBlockState(p);
					if (!existing.isAir() && !existing.is(Blocks.SHORT_GRASS) && !existing.is(Blocks.TALL_GRASS)) {
						continue;
					}
					BlockState toPlace = base;
					if (dy == height) {
						toPlace = random.nextFloat() < 0.25f ? glow : path;
					} else if (dy == height - 1 && random.nextFloat() < 0.3f) {
						toPlace = random.nextFloat() < 0.5f ? crystal : ore;
					} else if (dy < 0) {
						toPlace = sub;
					}
					level.setBlockAndUpdate(p, toPlace);
				}
			}
		}

		// a ring of portal blocks so the player can walk through
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				if (Math.abs(dx) != 2 && Math.abs(dz) != 2) {
					continue;
				}
				for (int dy = 0; dy < 3; dy++) {
					BlockPos p = origin.offset(dx, dy + 1, dz);
					if (level.getBlockState(p).isAir()) {
						level.setBlockAndUpdate(p, VCBlocks.portal(dim.id()).defaultBlockState());
					}
				}
			}
		}

		List<UUID> mobs = new ArrayList<>();
		int count = 3 + random.nextInt(3);
		for (int i = 0; i < count; i++) {
			BlockPos spawn = origin.offset(random.nextInt(7) - 3, 1 + random.nextInt(2), random.nextInt(7) - 3);
			Mob mob = spawnMob(level, dim, spawn, random);
			if (mob != null) {
				mobs.add(mob.getUUID());
			}
		}
		if (random.nextFloat() < 0.35f) {
			Mob boss = spawnMob(level, dim, origin.above(2), random, true);
			if (boss != null) {
				mobs.add(boss.getUUID());
				if (announce) {
					for (ServerPlayer player : level.players()) {
						player.sendSystemMessage(Component.translatable("vibecraft.bleed.boss",
								boss.getName()), false);
					}
				}
			}
		}

		Rift rift = new Rift(dim, level, origin, 0, 2400 + random.nextInt(1200), mobs);
		RIFTS.add(rift);
		level.playSound(null, origin, SoundEvents.PORTAL_TRIGGER, SoundSource.HOSTILE, 1.0f, 0.6f);
		if (announce) {
			for (ServerPlayer player : level.players()) {
				player.sendSystemMessage(Component.translatable("vibecraft.bleed.started", dim.name()), false);
			}
		}
		return rift;
	}

	private static Mob spawnMob(ServerLevel level, VCDimensions.Dim dim, BlockPos pos, RandomSource random) {
		return spawnMob(level, dim, pos, random, false);
	}

	private static Mob spawnMob(ServerLevel level, VCDimensions.Dim dim, BlockPos pos, RandomSource random,
			boolean boss) {
		EntityType<?> type = boss ? VCEntities.get(dim.boss()) : VCEntities.get(dim.monster());
		if (pos.getY() < level.getMinY() + 1 || pos.getY() > level.getMaxY() - 2) {
			return null;
		}
		if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.below()).isSolidRender()) {
			pos = pos.below();
		}
		Mob mob = (Mob) type.create(level, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
		if (mob == null) {
			return null;
		}
		mob.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360.0f, 0.0f);
		mob.setPersistenceRequired();
		level.addFreshEntity(mob);
		return mob;
	}

	private static void removeRift(Rift rift, boolean collapse) {
		RIFTS.remove(rift);
		if (!collapse) {
			return;
		}
		ServerLevel level = rift.level();
		for (UUID id : rift.mobs()) {
			var entity = level.getEntity(id);
			if (entity instanceof Mob mob) {
				mob.discard();
			}
		}
		BlockPos origin = rift.origin();
		for (int dx = -3; dx <= 3; dx++) {
			for (int dz = -3; dz <= 3; dz++) {
				for (int dy = -1; dy <= 4; dy++) {
					BlockPos p = origin.offset(dx, dy, dz);
					BlockState state = level.getBlockState(p);
					if (state.getBlock() instanceof com.vibecraft.block.VCPortalBlock) {
						level.setBlockAndUpdate(p, VCBlocks.base(rift.dim().id()).defaultBlockState());
					}
				}
			}
		}
		for (ServerPlayer player : level.players()) {
			player.sendSystemMessage(Component.translatable("vibecraft.bleed.ended"), false);
		}
	}

	/** Used by the client rift-sense key. */
	public static int activeCount() {
		return RIFTS.size();
	}

	public static int ticksUntilNext() {
		return Math.max(0, cooldown - tickCounter);
	}

	/** Nearest rift to a position, used by the rift compass. */
	public static Rift nearest(ServerLevel level, BlockPos pos) {
		Rift best = null;
		double bestDist = Double.MAX_VALUE;
		for (Rift rift : RIFTS) {
			if (rift.level() != level) {
				continue;
			}
			double d = rift.origin().distSqr(pos);
			if (d < bestDist) {
				bestDist = d;
				best = rift;
			}
		}
		return best;
	}

	/** Debug helper: the direction from one position to another. */
	public static Direction directionTo(BlockPos from, BlockPos to) {
		if (to.getX() > from.getX()) {
			return Direction.EAST;
		}
		if (to.getX() < from.getX()) {
			return Direction.WEST;
		}
		if (to.getZ() > from.getZ()) {
			return Direction.SOUTH;
		}
		return Direction.NORTH;
	}

	/** Blocks used when a rift collapses, exposed for the mechanic tweaks. */
	public static Block collapseBlock(VCDimensions.Dim dim) {
		return VCBlocks.base(dim.id());
	}
}