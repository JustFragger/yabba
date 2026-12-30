package com.latmod.yabba.block;

import com.latmod.yabba.YabbaConfig;
import com.latmod.yabba.YabbaRegistry;
import com.latmod.yabba.item.HammerItem;
import com.latmod.yabba.item.UpgradeItem;
import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * @author LatvianModder
 */
public class ItemBarrelBlock extends BaseEntityBlock
{
	public static final MapCodec<ItemBarrelBlock> CODEC = simpleCodec(ItemBarrelBlock::new);
	public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

	public static final EnumProperty<BarrelShape> SHAPE = EnumProperty.create("shape", BarrelShape.class);

	private static final Map<BarrelShape, Map<Direction, VoxelShape>> VOXEL_SHAPES = new EnumMap<>(BarrelShape.class);

	static
	{
		for (BarrelShape shape : BarrelShape.values())
		{
			Map<Direction, VoxelShape> map = new EnumMap<>(Direction.class);
			Direction.Plane.HORIZONTAL.forEach(facing -> map.put(facing, shape.createVoxelShape(facing)));
			VOXEL_SHAPES.put(shape, map);
		}
	}

	private static final int EXTRACT_COOLDOWN = 3;
	private static final int DOUBLE_CLICK_TICKS = 8;

	public ItemBarrelBlock(Properties properties)
	{
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SHAPE, BarrelShape.BARREL));
	}

	@Override
	protected MapCodec<ItemBarrelBlock> codec()
	{
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
	{
		builder.add(FACING, SHAPE);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		return VOXEL_SHAPES.get(state.getValue(SHAPE)).get(state.getValue(FACING));
	}

	@Override
	public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state)
	{
		ItemStack stack = super.getCloneItemStack(level, pos, state);
		state.getValue(SHAPE).applyToBarrelItem(stack);
		return stack;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context)
	{
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation)
	{
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror)
	{
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	protected RenderShape getRenderShape(BlockState state)
	{
		return RenderShape.MODEL;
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
	 * Upgrades are installed and the hammer changes the shape instead. This is also called with an empty hand.
	 */
	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		if (Block.byItem(stack.getItem()) instanceof ItemBarrelBlock)
		{
			return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION; // Allows placing barrels against each other
		}

		if (hand == InteractionHand.MAIN_HAND && !level.isClientSide && level.getBlockEntity(pos) instanceof ItemBarrelBlockEntity barrel)
		{
			if (stack.getItem() instanceof HammerItem)
			{
				level.setBlockAndUpdate(pos, state.setValue(SHAPE, HammerItem.getShape(stack)));
				return ItemInteractionResult.SUCCESS;
			}
			else if (stack.getItem() instanceof UpgradeItem upgrade)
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
		BarrelContents contents = stack.get(YabbaRegistry.BARREL_CONTENTS);
		BarrelUpgrades barrelUpgrades = stack.get(YabbaRegistry.BARREL_UPGRADES);
		List<ItemStack> upgrades = barrelUpgrades == null ? List.of() : barrelUpgrades.stacks();

		BarrelShape shape = BarrelShape.ofBarrelItem(stack);

		if (shape != BarrelShape.BARREL)
		{
			tooltip.add(Component.translatable("lang.yabba.model", shape.getDisplayName()));
		}

		if (contents != null)
		{
			tooltip.add(Component.translatable("lang.yabba.item", contents.item().getHoverName().copy().withStyle(ChatFormatting.YELLOW)));
		}

		tooltip.add(Component.translatable("yabba.tier").append(": ").append(Component.translatable(ItemBarrelBlockEntity.getTier(upgrades).getLangKey())));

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
