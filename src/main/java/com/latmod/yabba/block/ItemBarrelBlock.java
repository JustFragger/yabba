package com.latmod.yabba.block;

import com.latmod.yabba.YabbaConfig;
import com.latmod.yabba.YabbaRegistry;
import com.latmod.yabba.item.UpgradeItem;
import com.latmod.yabba.net.OpenBarrelSettingsPayload;
import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.List;

/**
 * @author LatvianModder
 */
public class ItemBarrelBlock extends SkinnedBlock
{
	public static final MapCodec<ItemBarrelBlock> CODEC = simpleCodec(ItemBarrelBlock::new);
	private static final int EXTRACT_COOLDOWN = 3;
	private static final int DOUBLE_CLICK_TICKS = 8;

	public ItemBarrelBlock(Properties properties)
	{
		super(BarrelShape.BARREL, properties);
	}

	@Override
	protected MapCodec<ItemBarrelBlock> codec()
	{
		return CODEC;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
	{
		return new ItemBarrelBlockEntity(pos, state);
	}

	/**
	 * Left-clicking the front takes items out. Creative players break the barrel instead, this isn't called for them.
	 */
	@Override
	protected void attack(BlockState state, Level level, BlockPos pos, Player player)
	{
		if (level.isClientSide || player.isCreative() || !(level.getBlockEntity(pos) instanceof ItemBarrelBlockEntity barrel))
		{
			return;
		}

		HitResult hit = player.pick(player.blockInteractionRange(), 1F, false);

		if (!(hit instanceof BlockHitResult blockHit) || !blockHit.getBlockPos().equals(pos) || blockHit.getDirection() != state.getValue(FACING))
		{
			return;
		}

		long time = level.getGameTime();

		if (time - barrel.lastClick >= EXTRACT_COOLDOWN)
		{
			barrel.lastClick = time;
			barrel.giveTo(player, player.isShiftKeyDown() == YabbaConfig.SNEAK_LEFT_CLICK_EXTRACTS_STACK.get());
		}
	}

	/**
	 * Right-click inserts the held stack, a second quick click inserts everything that matches from the inventory.
	 * Upgrades are installed and the hammer and painter change the look instead. This is also called with an empty hand,
	 * but while sneaking only if both hands are empty. That opens the settings.
	 */
	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		if (Block.byItem(stack.getItem()) instanceof ItemBarrelBlock)
		{
			return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION; // Allows placing barrels against each other
		}
		else if (useTool(stack, state, level, pos))
		{
			return ItemInteractionResult.sidedSuccess(level.isClientSide);
		}

		if (stack.isEmpty() && player.isShiftKeyDown())
		{
			if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer serverPlayer)
			{
				PacketDistributor.sendToPlayer(serverPlayer, new OpenBarrelSettingsPayload(pos));
			}

			return ItemInteractionResult.sidedSuccess(level.isClientSide);
		}

		if (hand == InteractionHand.MAIN_HAND && !level.isClientSide && level.getBlockEntity(pos) instanceof ItemBarrelBlockEntity barrel)
		{
			if (stack.getItem() instanceof UpgradeItem upgrade)
			{
				Component error = barrel.installUpgrade(stack, upgrade, player);

				if (error != null)
				{
					player.displayClientMessage(error, true);
				}

				return ItemInteractionResult.SUCCESS;
			}

			long time = level.getGameTime();

			if (time - barrel.lastClick <= DOUBLE_CLICK_TICKS)
			{
				barrel.insertAllFrom(player.getInventory());
			}
			else if (!stack.isEmpty())
			{
				barrel.insertFrom(player.getInventory(), player.getInventory().selected);
			}

			barrel.lastClick = time;
		}

		return ItemInteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag)
	{
		super.appendHoverText(stack, context, tooltip, flag);

		BarrelContents contents = stack.get(YabbaRegistry.BARREL_CONTENTS);
		BarrelUpgrades barrelUpgrades = stack.get(YabbaRegistry.BARREL_UPGRADES);
		List<ItemStack> upgrades = barrelUpgrades == null ? List.of() : barrelUpgrades.stacks();

		if (contents != null)
		{
			tooltip.add(Component.translatable("lang.yabba.item", contents.item().getHoverName().copy().withStyle(ChatFormatting.YELLOW)));
		}

		tooltip.add(Component.translatable("yabba.tier").append(": ").append(Component.translatable(ItemBarrelBlockEntity.getTier(upgrades).getLangKey())));

		if (stack.getOrDefault(YabbaRegistry.BARREL_SETTINGS, BarrelSettings.DEFAULT).locked())
		{
			tooltip.add(Component.translatable("barrel_config.locked"));
		}

		if (contents != null && !ItemBarrelBlockEntity.isCreative(upgrades))
		{
			tooltip.add(Component.translatable("lang.yabba.item_count_inf", contents.count()));
		}

		if (!upgrades.isEmpty())
		{
			tooltip.add(Component.translatable("lang.yabba.upgrades"));

			for (ItemStack upgrade : upgrades)
			{
				tooltip.add(Component.literal("> ").append(upgrade.getHoverName().copy().withStyle(ChatFormatting.YELLOW)));
			}
		}
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
	{
		return level.isClientSide ? null : createTickerHelper(type, YabbaRegistry.ITEM_BARREL_ENTITY.get(), ItemBarrelBlockEntity::serverTick);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack)
	{
		super.setPlacedBy(level, pos, state, placer, stack);

		// The contents are only restored after neighbors were told about the new block
		if (!level.isClientSide && level.getBlockEntity(pos) instanceof ItemBarrelBlockEntity barrel)
		{
			barrel.updateRedstoneConnection();
		}
	}

	// Redstone comes out of the back. The direction points from the neighbor to the barrel, so there it equals the facing.

	@Override
	protected boolean isSignalSource(BlockState state)
	{
		return true;
	}

	@Override
	protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction)
	{
		return direction == state.getValue(FACING) && level.getBlockEntity(pos) instanceof ItemBarrelBlockEntity barrel ? barrel.getSignal() : 0;
	}

	@Override
	public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction direction)
	{
		return direction == state.getValue(FACING) && level.getBlockEntity(pos) instanceof ItemBarrelBlockEntity barrel && barrel.hasUpgrade(YabbaRegistry.UPGRADE_REDSTONE_OUT);
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random)
	{
		if (!(level.getBlockEntity(pos) instanceof ItemBarrelBlockEntity barrel) || !barrel.hasUpgrade(YabbaRegistry.UPGRADE_SMELTING))
		{
			return;
		}

		AABB bounds = state.getShape(level, pos).bounds().move(pos);

		for (Direction side : Direction.Plane.HORIZONTAL)
		{
			for (int i = 0; i < 2; i++)
			{
				addSideParticle(level, bounds, side, random, ParticleTypes.FLAME, 1D);
				addSideParticle(level, bounds, side, random, ParticleTypes.SMOKE, 0.3D);
			}
		}
	}

	private static void addSideParticle(Level level, AABB bounds, Direction side, RandomSource random, ParticleOptions particle, double maxHeight)
	{
		double x = Mth.lerp(side.getStepX() == 0 ? random.nextDouble() : Math.max(side.getStepX(), 0), bounds.minX, bounds.maxX);
		double z = Mth.lerp(side.getStepZ() == 0 ? random.nextDouble() : Math.max(side.getStepZ(), 0), bounds.minZ, bounds.maxZ);
		level.addParticle(particle, x, bounds.minY + random.nextDouble() * maxHeight, z, 0D, 0D, 0D);
	}

	@Override
	public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion)
	{
		if (level.getBlockEntity(pos) instanceof ItemBarrelBlockEntity barrel && barrel.hasUpgrade(YabbaRegistry.UPGRADE_OBSIDIAN_SHELL))
		{
			return Float.MAX_VALUE;
		}

		return super.getExplosionResistance(state, level, pos, explosion);
	}
}
