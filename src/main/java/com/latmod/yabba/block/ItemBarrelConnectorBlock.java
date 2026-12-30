package com.latmod.yabba.block;

import com.latmod.yabba.net.OpenConnectorPayload;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Gives access to all barrels that touch it or each other.
 *
 * @author LatvianModder
 */
public class ItemBarrelConnectorBlock extends BaseEntityBlock
{
	public static final MapCodec<ItemBarrelConnectorBlock> CODEC = simpleCodec(ItemBarrelConnectorBlock::new);

	public ItemBarrelConnectorBlock(Properties properties)
	{
		super(properties);
	}

	@Override
	protected MapCodec<ItemBarrelConnectorBlock> codec()
	{
		return CODEC;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
	{
		return new ItemBarrelConnectorBlockEntity(pos, state);
	}

	@Override
	protected RenderShape getRenderShape(BlockState state)
	{
		return RenderShape.MODEL;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit)
	{
		if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof ItemBarrelConnectorBlockEntity connector)
		{
			connector.refresh();
			PacketDistributor.sendToPlayer(serverPlayer, new OpenConnectorPayload(pos, connector.getBarrels().stream().map(BlockEntity::getBlockPos).toList()));
		}

		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random)
	{
		for (int i = 0; i < 10; i++)
		{
			level.addParticle(ParticleTypes.PORTAL, pos.getX() + random.nextFloat(), pos.getY(), pos.getZ() + random.nextFloat(), 0D, 0D, 0D);
		}
	}
}
