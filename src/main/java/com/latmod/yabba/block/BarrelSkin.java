package com.latmod.yabba.block;

import com.latmod.yabba.Yabba;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.InfestedBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;

/**
 * What a barrel looks like it is made of, selected with the painter. A skin is the ID of the block that provides the textures.
 * It's stored as an ID rather than a block, so that barrels survive when the mod that added the block is removed.
 */
public final class BarrelSkin
{
	public static final ResourceLocation DEFAULT = BuiltInRegistries.BLOCK.getKey(Blocks.OAK_PLANKS);

	static final String KEY = "Skin";

	private BarrelSkin()
	{
	}

	/**
	 * @return the block of the skin, or oak planks if it doesn't exist
	 */
	public static Block getBlock(ResourceLocation skin)
	{
		return BuiltInRegistries.BLOCK.getOptional(skin).filter(block -> !(block instanceof SkinnedBlock)).orElse(Blocks.OAK_PLANKS);
	}

	public static Component getDisplayName(ResourceLocation skin)
	{
		return getBlock(skin).getName();
	}

	/**
	 * All full blocks with a normal model can be used, including ones from other mods but not from this one.
	 */
	public static boolean isSelectable(Block block)
	{
		if (BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(Yabba.MOD_ID) || block instanceof InfestedBlock || block.asItem() == Items.AIR)
		{
			return false;
		}

		BlockState state = block.defaultBlockState();
		return state.getRenderShape() == RenderShape.MODEL && Block.isShapeFullBlock(state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
	}

	public static List<ResourceLocation> getSelectableSkins()
	{
		return BuiltInRegistries.BLOCK.stream().filter(BarrelSkin::isSelectable).map(BuiltInRegistries.BLOCK::getKey).toList();
	}

	public static ResourceLocation ofItem(ItemStack stack)
	{
		return load(BlockItem.getBlockEntityData(stack));
	}

	static ResourceLocation load(@Nullable CompoundTag tag)
	{
		ResourceLocation skin = tag != null && tag.contains(KEY) ? ResourceLocation.tryParse(tag.getString(KEY)) : null;
		return skin == null ? DEFAULT : skin;
	}

	/**
	 * Blocks with the default skin get no extra data, so that they stack with crafted ones.
	 */
	public static void applyToItem(ItemStack stack, ResourceLocation skin)
	{
		if (!skin.equals(DEFAULT))
		{
			stack.getOrCreateTagElement(BlockItem.BLOCK_ENTITY_TAG).putString(KEY, skin.toString());
		}
	}
}
