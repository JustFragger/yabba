package com.latmod.yabba.block;

import com.mojang.serialization.Codec;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

/**
 * The look of a barrel, selected with the hammer.
 *
 * @author LatvianModder
 */
public enum BarrelShape implements StringRepresentable
{
	BARREL("barrel", 0, true),
	CRATE("crate", 0, true),
	BLOCK_WINDOW("block_window", 0, true),
	BLOCK_BORDERS("block_borders", 0, true),
	COVER("cover", 14, false),
	PANEL("panel", 12, false),
	SLAB("slab", 8, false),
	BLOCK("block", 0, false);

	public static final Codec<BarrelShape> CODEC = StringRepresentable.fromEnum(BarrelShape::values);
	public static final StreamCodec<FriendlyByteBuf, BarrelShape> STREAM_CODEC = NeoForgeStreamCodecs.enumCodec(BarrelShape.class);

	private final String name;

	/** Distance of the front from the edge of the block space, from 0 to 1. */
	public final float frontDepth;

	/** Whether the item is drawn behind the front instead of on it. */
	public final boolean recessed;

	BarrelShape(String name, int frontPixels, boolean recessed)
	{
		this.name = name;
		this.frontDepth = frontPixels / 16F;
		this.recessed = recessed;
	}

	@Override
	public String getSerializedName()
	{
		return name;
	}

	public Component getDisplayName()
	{
		return Component.translatable("yabba.yabba_model." + name);
	}

	/**
	 * The barrel sits at the back of its block space, with the front facing the given direction.
	 */
	VoxelShape createVoxelShape(Direction facing)
	{
		double d = frontDepth;

		return switch (facing)
		{
			case SOUTH -> Shapes.box(0, 0, 0, 1, 1, 1 - d);
			case WEST -> Shapes.box(d, 0, 0, 1, 1, 1);
			case EAST -> Shapes.box(0, 0, 0, 1 - d, 1, 1);
			default -> Shapes.box(0, 0, d, 1, 1, 1);
		};
	}

	public static BarrelShape ofItem(ItemStack stack)
	{
		BarrelShape shape = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).get(SkinnedBlock.SHAPE);
		return shape == null ? getDefault(stack) : shape;
	}

	private static BarrelShape getDefault(ItemStack stack)
	{
		return Block.byItem(stack.getItem()).defaultBlockState().getOptionalValue(SkinnedBlock.SHAPE).orElse(BARREL);
	}

	/**
	 * Blocks with their default shape get no extra data, so that they stack with crafted ones.
	 */
	public void applyToItem(ItemStack stack)
	{
		if (this != getDefault(stack))
		{
			stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(SkinnedBlock.SHAPE, this));
		}
	}
}
