package com.latmod.yabba.client;

import com.latmod.yabba.block.BarrelShape;
import com.latmod.yabba.block.BarrelSkin;
import com.latmod.yabba.block.SkinnedBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Function;

/**
 * A block model with a fixed skin, drawn as an item.
 */
class SkinnedItemModel extends BakedModelWrapper<BakedModel>
{
	private final List<BakedModel> passes;

	SkinnedItemModel(SkinnedModel model, ResourceLocation skin)
	{
		super(model);
		boolean translucent = model.getTextures(skin).renderType() == RenderType.translucent();

		passes = List.of(
				new Pass(model, translucent ? Sheets.translucentCullBlockSheet() : Sheets.cutoutBlockSheet(), side -> model.getSkinQuads(skin, side)),
				new Pass(model, Sheets.cutoutBlockSheet(), model::getFrontQuads)
		);
	}

	@Override
	public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean leftHand)
	{
		// The wrapped model would return itself, without the skin
		getTransforms().getTransform(context).apply(leftHand, pose);
		return this;
	}

	@Override
	public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous)
	{
		return passes;
	}

	private static class Pass extends BakedModelWrapper<BakedModel>
	{
		private final RenderType renderType;
		private final Function<Direction, List<BakedQuad>> quads;

		private Pass(BakedModel model, RenderType renderType, Function<Direction, List<BakedQuad>> quads)
		{
			super(model);
			this.renderType = renderType;
			this.quads = quads;
		}

		@Override
		public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand)
		{
			return quads.apply(side);
		}

		@Override
		public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand, ModelData data, @Nullable RenderType renderType)
		{
			return quads.apply(side);
		}

		@Override
		public List<RenderType> getRenderTypes(ItemStack stack, boolean fabulous)
		{
			return List.of(renderType);
		}
	}

	/**
	 * The model the game knows for the item. Picks the real one based on the shape and skin of the stack.
	 */
	static class Selector extends BakedModelWrapper<BakedModel>
	{
		private final ItemOverrides overrides = new ItemOverrides()
		{
			@Override
			public BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed)
			{
				BlockState state = Block.byItem(stack.getItem()).defaultBlockState();

				if (state.getBlock() instanceof SkinnedBlock)
				{
					state = state.setValue(SkinnedBlock.SHAPE, BarrelShape.ofItem(stack));

					if (Minecraft.getInstance().getBlockRenderer().getBlockModel(state) instanceof SkinnedModel skinned)
					{
						return skinned.getItemModel(BarrelSkin.ofItem(stack));
					}
				}

				return model;
			}
		};

		Selector(BakedModel original)
		{
			super(original);
		}

		@Override
		public ItemOverrides getOverrides()
		{
			return overrides;
		}
	}
}
