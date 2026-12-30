package com.latmod.yabba.block;

import com.latmod.yabba.YabbaConfig;
import com.latmod.yabba.YabbaRegistry;
import com.latmod.yabba.menu.AntibarrelMenu;
import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/**
 * Stores a lot of non-stackable items.
 *
 * @author LatvianModder
 */
public class AntibarrelBlock extends BaseEntityBlock
{
	public static final MapCodec<AntibarrelBlock> CODEC = simpleCodec(AntibarrelBlock::new);

	public AntibarrelBlock(Properties properties)
	{
		super(properties);
	}

	@Override
	protected MapCodec<AntibarrelBlock> codec()
	{
		return CODEC;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
	{
		return new AntibarrelBlockEntity(pos, state);
	}

	@Override
	protected RenderShape getRenderShape(BlockState state)
	{
		return RenderShape.MODEL;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit)
	{
		if (!level.isClientSide && level.getBlockEntity(pos) instanceof AntibarrelBlockEntity antibarrel)
		{
			player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new AntibarrelMenu(id, inventory, antibarrel), getName()));
		}

		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag)
	{
		tooltip.add(Component.translatable("block.yabba.antibarrel.tooltip").withStyle(ChatFormatting.GRAY));
		AntibarrelContents contents = stack.get(YabbaRegistry.ANTIBARREL_CONTENTS);

		if (contents != null)
		{
			tooltip.add(Component.translatable("block.yabba.antibarrel.items", contents.getItemCount(), contents.entries().size(), YabbaConfig.ANTIBARREL_CAPACITY.get()));
		}
	}
}
