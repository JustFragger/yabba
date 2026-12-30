package com.latmod.yabba.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Has the shapes and skins of a barrel, but doesn't store anything.
 *
 * @author LatvianModder
 */
public class DecorativeBlock extends SkinnedBlock
{
	public static final MapCodec<DecorativeBlock> CODEC = simpleCodec(DecorativeBlock::new);

	public DecorativeBlock(Properties properties)
	{
		super(BarrelShape.CRATE, properties);
	}

	@Override
	protected MapCodec<DecorativeBlock> codec()
	{
		return CODEC;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
	{
		return new DecorativeBlockEntity(pos, state);
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		return useTool(stack, state, level, pos) ? ItemInteractionResult.sidedSuccess(level.isClientSide) : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
	}
}
