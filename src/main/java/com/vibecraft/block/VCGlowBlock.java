package com.vibecraft.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** A light-emitting decorative block. Light level comes from the block properties. */
public class VCGlowBlock extends Block {
	public VCGlowBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected boolean propagatesSkylightDown(BlockState state) {
		return true;
	}
}
