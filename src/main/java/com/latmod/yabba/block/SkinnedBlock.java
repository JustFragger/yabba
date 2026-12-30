package com.latmod.yabba.block;

import com.latmod.yabba.item.HammerItem;
import com.latmod.yabba.item.PainterItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * A block that can be changed with the hammer and painter.
 *
 * @author LatvianModder
 */
public abstract class SkinnedBlock extends BaseEntityBlock
{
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

	protected SkinnedBlock(BarrelShape defaultShape, Properties properties)
	{
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SHAPE, defaultShape));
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
	public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state)
	{
		ItemStack stack = super.getCloneItemStack(level, pos, state);
		state.getValue(SHAPE).applyToItem(stack);

		if (level.getBlockEntity(pos) instanceof SkinnedBlockEntity entity)
		{
			BarrelSkin.applyToItem(stack, entity.getSkin());
		}

		return stack;
	}

	/**
	 * Hides the faces between equal blocks, which would be visible with transparent skins.
	 */
	@Override
	public boolean hidesNeighborFace(BlockGetter level, BlockPos pos, BlockState state, BlockState neighborState, Direction dir)
	{
		if (!(neighborState.getBlock() instanceof SkinnedBlock) || state.getValue(SHAPE) != neighborState.getValue(SHAPE))
		{
			return false;
		}

		BarrelShape shape = state.getValue(SHAPE);
		Direction facing = state.getValue(FACING);

		if (shape != BarrelShape.BLOCK && facing != neighborState.getValue(FACING) || shape.frontDepth > 0F && dir.getAxis() == facing.getAxis())
		{
			return false;
		}

		return level.getBlockEntity(pos) instanceof SkinnedBlockEntity entity
				&& level.getBlockEntity(pos.relative(dir)) instanceof SkinnedBlockEntity neighbor
				&& entity.getSkin().equals(neighbor.getSkin());
	}

	@Override
	public boolean supportsExternalFaceHiding(BlockState state)
	{
		return true;
	}

	/**
	 * @return true if the stack is a hammer or painter, which was then used on the block
	 */
	protected static boolean useTool(ItemStack stack, BlockState state, Level level, BlockPos pos)
	{
		if (stack.getItem() instanceof HammerItem)
		{
			if (!level.isClientSide)
			{
				level.setBlockAndUpdate(pos, state.setValue(SHAPE, HammerItem.getShape(stack)));
			}

			return true;
		}
		else if (stack.getItem() instanceof PainterItem)
		{
			if (!level.isClientSide && level.getBlockEntity(pos) instanceof SkinnedBlockEntity entity)
			{
				entity.setSkin(BarrelSkin.ofItem(stack));
			}

			return true;
		}

		return false;
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag)
	{
		BarrelShape shape = BarrelShape.ofItem(stack);
		ResourceLocation skin = BarrelSkin.ofItem(stack);

		if (shape != defaultBlockState().getValue(SHAPE))
		{
			tooltip.add(Component.translatable("lang.yabba.model", shape.getDisplayName()));
		}

		if (!skin.equals(BarrelSkin.DEFAULT))
		{
			tooltip.add(Component.translatable("lang.yabba.skin", BarrelSkin.getDisplayName(skin)));
		}
	}
}
