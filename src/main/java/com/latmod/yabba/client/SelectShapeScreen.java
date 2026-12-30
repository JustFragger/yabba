package com.latmod.yabba.client;

import com.latmod.yabba.YabbaRegistry;
import com.latmod.yabba.block.BarrelShape;
import com.latmod.yabba.item.HammerItem;
import com.latmod.yabba.net.SelectShapePayload;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * @author LatvianModder
 */
class SelectShapeScreen extends Screen
{
	private static final int COLUMNS = 4;
	private static final int BUTTON_SIZE = 40;
	private static final int SPACING = 44;

	SelectShapeScreen()
	{
		super(YabbaRegistry.HAMMER.get().getDescription());
	}

	@Override
	protected void init()
	{
		BarrelShape[] shapes = BarrelShape.values();
		int rows = (shapes.length + COLUMNS - 1) / COLUMNS;
		int left = (width - COLUMNS * SPACING + SPACING - BUTTON_SIZE) / 2;
		int top = (height - rows * SPACING + SPACING - BUTTON_SIZE) / 2;

		for (int i = 0; i < shapes.length; i++)
		{
			addRenderableWidget(new ShapeButton(left + i % COLUMNS * SPACING, top + i / COLUMNS * SPACING, shapes[i]));
		}
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
	{
		super.render(graphics, mouseX, mouseY, partialTick);
		graphics.drawCenteredString(font, title, width / 2, height / 2 - SPACING - 16, 0xFFFFFF);
	}

	@Override
	public boolean isPauseScreen()
	{
		return false;
	}

	private class ShapeButton extends AbstractButton
	{
		private final BarrelShape shape;
		private final ItemStack icon;

		private ShapeButton(int x, int y, BarrelShape shape)
		{
			super(x, y, BUTTON_SIZE, BUTTON_SIZE, shape.getDisplayName());
			this.shape = shape;
			icon = new ItemStack(YabbaRegistry.ITEM_BARREL_ITEM.get());
			shape.applyToBarrelItem(icon);
			setTooltip(Tooltip.create(shape.getDisplayName()));
		}

		@Override
		public void onPress()
		{
			PacketDistributor.sendToServer(new SelectShapePayload(shape));
			onClose();
		}

		@Override
		protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
		{
			super.renderWidget(graphics, mouseX, mouseY, partialTick);

			graphics.pose().pushPose();
			graphics.pose().translate(getX() + 4F, getY() + 4F, 0F);
			graphics.pose().scale(2F, 2F, 1F);
			graphics.renderItem(icon, 0, 0);
			graphics.pose().popPose();

			if (minecraft.player != null && HammerItem.getShape(minecraft.player.getMainHandItem()) == shape)
			{
				graphics.renderOutline(getX() - 1, getY() - 1, width + 2, height + 2, 0xFF5BF77F);
			}
		}

		@Override
		public void renderString(GuiGraphics graphics, Font font, int color)
		{
			// The icon and tooltip replace the text
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput output)
		{
			defaultButtonNarrationText(output);
		}
	}
}
