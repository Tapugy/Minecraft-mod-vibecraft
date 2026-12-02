package com.vibecraft.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.vibecraft.VCDimensions;
import com.vibecraft.VCBlocks;
import com.vibecraft.VCItems;

/**
 * A portal frame block. Walking into it warps you to the matching dimension, but only
 * if you carry that dimension's key. This is the main progression gate of the mod.
 */
public class VCPortalBlock extends Block implements Portal {
	private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 16.0);

	private final VCDimensions.Dim dim;

	public VCPortalBlock(VCDimensions.Dim dim, Properties properties) {
		super(properties);
		this.dim = dim;
	}

	public VCDimensions.Dim dim() {
		return dim;
	}

	@Override
	protected VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
			CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
			CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected boolean propagatesSkylightDown(BlockState state) {
		return false;
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
			InsideBlockEffectApplier applier, boolean isClientSide) {
		if (isClientSide || level.isClientSide()) {
			return;
		}
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		if (entity instanceof ServerPlayer player && !player.isCreative()) {
			ItemStack key = VCItems.keyFor(dim);
			if (!player.getInventory().contains(key)) {
				if (player.tickCount % 60 == 0) {
					player.sendSystemMessage(Component.translatable("vibecraft.portal.locked"), true);
				}
				return;
			}
		}
		TeleportTransition transition = getPortalDestination(serverLevel, entity, pos);
		if (transition != null) {
			entity.teleportToPortalDestination(serverLevel, transition);
		}
	}

	@Override
	public TeleportTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
		ResourceKey<net.minecraft.world.level.Level> key = ResourceKey.create(
				net.minecraft.core.registries.Registries.DIMENSION, dim.dimensionId());
		ServerLevel target = level.getServer().getLevel(key);
		if (target == null) {
			return null;
		}
		BlockPos spawn = findSpawn(target);
		Vec3 dest = new Vec3(spawn.getX() + 0.5, spawn.getY() + 1.0, spawn.getZ() + 0.5);
		return new TeleportTransition(target, dest, Vec3.ZERO, entity.getYRot(), entity.getXRot(),
				TeleportTransition.PLAY_PORTAL_SOUND);
	}

	private static BlockPos findSpawn(ServerLevel level) {
		BlockPos shared = level.getRespawnData().globalPos().pos();
		BlockPos.MutableBlockPos cursor = shared.mutable();
		for (int i = 0; i < 24; i++) {
			if (level.getBlockState(cursor).isAir() && level.getBlockState(cursor.above()).isAir()) {
				return cursor.immutable();
			}
			cursor.move(0, 1, 0);
		}
		return shared;
	}

	@Override
	public Portal.Transition getLocalTransition() {
		return Portal.Transition.CONFUSION;
	}

	@Override
	public int getPortalTransitionTime(ServerLevel level, Entity entity) {
		return 40;
	}

	/** Builds a ring of portal blocks, used by the rift events. */
	public static void buildFrame(ServerLevel level, BlockPos center, VCDimensions.Dim dim) {
		BlockState portal = VCBlocks.portal(dim.id()).defaultBlockState();
		int radius = 2;
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				if (Math.abs(dx) != radius && Math.abs(dz) != radius) {
					continue;
				}
				for (int dy = 0; dy < 4; dy++) {
					BlockPos p = center.offset(dx, dy, dz);
					if (level.getBlockState(p).isAir()) {
						level.setBlockAndUpdate(p, portal);
					}
				}
			}
		}
	}

	public static boolean isPortalBlock(BlockState state) {
		return state.getBlock() instanceof VCPortalBlock;
	}

	public static boolean touchesFrame(LevelReader level, BlockPos pos) {
		for (Direction dir : Direction.Plane.HORIZONTAL) {
			if (isPortalBlock(level.getBlockState(pos.relative(dir)))) {
				return true;
			}
		}
		return false;
	}

	public static boolean frameComplete(Level level, BlockPos pos, VCDimensions.Dim dim) {
		Block base = VCBlocks.get(dim.id() + "_base");
		BlockState below = level.getBlockState(pos.below());
		return below.is(base) || below.is(Blocks.OBSIDIAN);
	}
}