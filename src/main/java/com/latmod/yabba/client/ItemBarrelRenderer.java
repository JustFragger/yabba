package com.latmod.yabba.client;

import com.latmod.yabba.block.BarrelShape;
import com.latmod.yabba.block.ItemBarrelBlock;
import com.latmod.yabba.block.ItemBarrelBlockEntity;
import com.latmod.yabba.core.BarrelMath;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Draws the stored item in the window of the barrel, and its count and name while the player looks at it.
 *
 * @author LatvianModder
 */
public class ItemBarrelRenderer implements BlockEntityRenderer<ItemBarrelBlockEntity>
{
	private static final float TEXT_OFFSET = 0.005F; // Just in front of the block
	private static final float ICON_OFFSET = 0.012F; // For shapes without a window
	private static final float WINDOW_ICON_OFFSET = -0.04F; // Between the window and the wood behind it
	private static final float ICON_SIZE = 0.4F;
	private static final float ICON_THICKNESS = 0.02F;

	private final ItemRenderer itemRenderer;
	private final Font font;

	public ItemBarrelRenderer(BlockEntityRendererProvider.Context context)
	{
		itemRenderer = context.getItemRenderer();
		font = context.getFont();
	}

	@Override
	public void render(ItemBarrelBlockEntity barrel, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay)
	{
		ItemStack item = barrel.getStoredItem();

		if (item.isEmpty())
		{
			return;
		}

		// From here on the origin is the center of the block, +Z points out of the front and +Y points up
		pose.pushPose();
		pose.translate(0.5F, 0.5F, 0.5F);
		pose.mulPose(Axis.YP.rotationDegrees(-barrel.getBlockState().getValue(ItemBarrelBlock.FACING).toYRot()));

		BarrelShape shape = barrel.getBlockState().getValue(ItemBarrelBlock.SHAPE);
		float front = 0.5F - shape.frontDepth;

		renderIcon(barrel, item, front + (shape.recessed ? WINDOW_ICON_OFFSET : ICON_OFFSET), pose, buffers, light);

		if (isLookedAt(barrel))
		{
			renderText(Component.literal(getCountText(barrel, item)), 0.425F, front, pose, buffers);
			renderText(Component.literal(ChatFormatting.stripFormatting(item.getHoverName().getString())).withStyle(ChatFormatting.BOLD), -0.3F, front, pose, buffers);
		}

		pose.popPose();
	}

	private static String getCountText(ItemBarrelBlockEntity barrel, ItemStack item)
	{
		if (barrel.isCreative())
		{
			return "INF";
		}
		else if (!Minecraft.getInstance().player.isShiftKeyDown())
		{
			return BarrelMath.formatCount(barrel.getCount(), item.getMaxStackSize());
		}
		else if (barrel.getTier().hasInfiniteCapacity())
		{
			return Integer.toString(barrel.getCount());
		}

		return barrel.getCount() + " / " + barrel.getCapacity(item);
	}

	private void renderIcon(ItemBarrelBlockEntity barrel, ItemStack item, float z, PoseStack pose, MultiBufferSource buffers, int light)
	{
		BakedModel model = itemRenderer.getModel(item, barrel.getLevel(), null, 0);

		pose.pushPose();
		pose.translate(0F, 0F, z);

		// Only flatten the shape. PoseStack.scale() would flatten the normals too, which removes the shading of blocks.
		pose.last().pose().scale(ICON_SIZE, ICON_SIZE, ICON_THICKNESS);

		// Shade the icon the same way for every barrel direction: blocks as if seen upright, flat items fully lit
		pose.last().normal().rotationX((float) Math.toRadians(model.usesBlockLight() ? -30D : -90D));

		itemRenderer.render(item, ItemDisplayContext.GUI, false, pose, buffers, light, OverlayTexture.NO_OVERLAY, model);
		pose.popPose();
	}

	private void renderText(Component text, float y, float front, PoseStack pose, MultiBufferSource buffers)
	{
		int width = font.width(text);
		float scale = 1F / Math.max(width + 10, 64);

		pose.pushPose();
		pose.translate(0F, y, front + TEXT_OFFSET);
		pose.scale(scale, -scale, scale);
		font.drawInBatch(text, -width / 2F, 0F, 0xFFFFFFFF, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
		pose.popPose();
	}

	private static boolean isLookedAt(ItemBarrelBlockEntity barrel)
	{
		return Minecraft.getInstance().hitResult instanceof BlockHitResult hit
				&& hit.getType() == HitResult.Type.BLOCK
				&& hit.getBlockPos().equals(barrel.getBlockPos());
	}
}
