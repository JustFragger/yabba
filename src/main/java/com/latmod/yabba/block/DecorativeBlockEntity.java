package com.latmod.yabba.block;

import com.latmod.yabba.YabbaRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * @author LatvianModder
 */
public class DecorativeBlockEntity extends SkinnedBlockEntity
{
	public DecorativeBlockEntity(BlockPos pos, BlockState state)
	{
		super(YabbaRegistry.DECORATIVE_BLOCK_ENTITY.get(), pos, state);
	}
}
