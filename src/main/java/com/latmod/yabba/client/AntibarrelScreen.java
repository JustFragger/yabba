package com.latmod.yabba.client;

import com.latmod.yabba.YabbaConfig;
import com.latmod.yabba.block.AntibarrelContents;
import com.latmod.yabba.core.BarrelMath;
import com.latmod.yabba.menu.AntibarrelMenu;
import com.latmod.yabba.net.AntibarrelClickPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * @author LatvianModder
 */
class AntibarrelScreen extends AbstractContainerScreen<AntibarrelMenu>
{
	private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");
	private static final int COLUMNS = 8; // The scrollbar replaces the ninth one of the texture
	private static final int ROWS = AntibarrelMenu.ROWS;
	private static final int CELL = 18;
	private static final int GRID_LEFT = 7;
	private static final int GRID_TOP = 17;
	private static final int TOP_HEIGHT = GRID_TOP + ROWS * CELL;
	private static final int BOTTOM_HEIGHT = 96;

	private final RowScroller scroller = new RowScroller(ROWS, CELL);
	private List<AntibarrelContents.Entry> entries = List.of();
	private Component info = Component.empty();
	private int shownChanges;
	private boolean clickedGrid = false;

	AntibarrelScreen(AntibarrelMenu menu, Inventory inventory, Component title)
	{
		super(menu, inventory, title);
		imageHeight = TOP_HEIGHT + BOTTOM_HEIGHT;
		inventoryLabelY = TOP_HEIGHT + 3;
		shownChanges = menu.getStorage().getChanges() - 1;
	}

	@Override
	protected void init()
	{
		super.init();
		scroller.setPosition(leftPos + GRID_LEFT + COLUMNS * CELL + 6, topPos + GRID_TOP);
	}

	private void updateEntries()
	{
		int changes = menu.getStorage().getChanges();

		if (shownChanges == changes)
		{
			return;
		}

		shownChanges = changes;
		AntibarrelContents contents = menu.getStorage().getContents();
		entries = contents.entries().stream()
				.sorted(Comparator.<AntibarrelContents.Entry>comparingInt(entry -> BuiltInRegistries.ITEM.getId(entry.item().getItem())).thenComparingInt(entry -> entry.item().getDamageValue()))
				.toList();
		info = Component.translatable("block.yabba.antibarrel.items", contents.getItemCount(), entries.size(), YabbaConfig.ANTIBARREL_CAPACITY.get());
		scroller.setRows(Mth.positiveCeilDiv(entries.size(), COLUMNS));
	}

	private boolean isInGrid(double mouseX, double mouseY)
	{
		return isHovering(GRID_LEFT + 1, GRID_TOP + 1, COLUMNS * CELL - 2, ROWS * CELL - 2, mouseX, mouseY);
	}

	@Nullable
	private AntibarrelContents.Entry getEntryAt(double mouseX, double mouseY)
	{
		if (!isInGrid(mouseX, mouseY))
		{
			return null;
		}

		int index = (getRow(mouseY) + scroller.getFirstRow()) * COLUMNS + getColumn(mouseX);
		return index < entries.size() ? entries.get(index) : null;
	}

	private int getColumn(double mouseX)
	{
		return (int) (mouseX - leftPos - GRID_LEFT) / CELL;
	}

	private int getRow(double mouseY)
	{
		return (int) (mouseY - topPos - GRID_TOP) / CELL;
	}

	Optional<ItemStack> getItemAt(double mouseX, double mouseY)
	{
		return Optional.ofNullable(getEntryAt(mouseX, mouseY)).map(AntibarrelContents.Entry::item);
	}

	Rect2i getCellAt(double mouseX, double mouseY)
	{
		return new Rect2i(leftPos + GRID_LEFT + 1 + getColumn(mouseX) * CELL, topPos + GRID_TOP + 1 + getRow(mouseY) * CELL, 16, 16);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
	{
		updateEntries();
		super.render(graphics, mouseX, mouseY, partialTick);
		renderTooltip(graphics, mouseX, mouseY);
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY)
	{
		graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, TOP_HEIGHT);
		graphics.blit(BACKGROUND, leftPos, topPos + TOP_HEIGHT, 0, 126, imageWidth, BOTTOM_HEIGHT);
		int gridRight = leftPos + GRID_LEFT + COLUMNS * CELL;
		graphics.fill(gridRight, topPos + GRID_TOP, gridRight + CELL, topPos + TOP_HEIGHT, 0xFFC6C6C6);
		scroller.render(graphics);

		AntibarrelContents.Entry hovered = getEntryAt(mouseX, mouseY);
		int first = scroller.getFirstRow() * COLUMNS;

		for (int i = first; i < Math.min(first + ROWS * COLUMNS, entries.size()); i++)
		{
			AntibarrelContents.Entry entry = entries.get(i);
			int x = leftPos + GRID_LEFT + 1 + (i - first) % COLUMNS * CELL;
			int y = topPos + GRID_TOP + 1 + (i - first) / COLUMNS * CELL;
			graphics.renderItem(entry.item(), x, y);
			graphics.renderItemDecorations(font, entry.item(), x, y, "");

			if (entry.count() > 1)
			{
				String text = BarrelMath.formatShort(entry.count());
				graphics.pose().pushPose();
				graphics.pose().translate(x + 16F - font.width(text) * 0.5F, y + 12F, 200F);
				graphics.pose().scale(0.5F, 0.5F, 1F);
				graphics.drawString(font, text, 0, 0, 0xFFFFFF);
				graphics.pose().popPose();
			}

			if (entry == hovered)
			{
				renderSlotHighlight(graphics, x, y, 0);
			}
		}
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY)
	{
		graphics.drawString(font, info, titleLabelX, titleLabelY, 0x404040, false);
		graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
	}

	@Override
	protected void renderTooltip(GuiGraphics graphics, int x, int y)
	{
		AntibarrelContents.Entry entry = getEntryAt(x, y);

		if (entry == null || !menu.getCarried().isEmpty())
		{
			super.renderTooltip(graphics, x, y);
			return;
		}

		List<Component> lines = new ArrayList<>(getTooltipFromContainerItem(entry.item()));
		lines.add(Component.translatable("lang.yabba.item_count_inf", entry.count()).withStyle(ChatFormatting.GRAY));
		graphics.renderTooltip(font, lines, entry.item().getTooltipImage(), entry.item(), x, y);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button)
	{
		if (scroller.mouseClicked(mouseX, mouseY, button))
		{
			return true;
		}
		else if (!isInGrid(mouseX, mouseY))
		{
			return super.mouseClicked(mouseX, mouseY, button);
		}

		clickedGrid = true;
		AntibarrelContents.Entry entry = getEntryAt(mouseX, mouseY);

		if (button == 0 && !menu.getCarried().isEmpty())
		{
			PacketDistributor.sendToServer(new AntibarrelClickPayload(menu.containerId, ItemStack.EMPTY, false));
		}
		else if (button == 0 && entry != null)
		{
			PacketDistributor.sendToServer(new AntibarrelClickPayload(menu.containerId, entry.item(), hasShiftDown()));
		}

		return true;
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY)
	{
		return scroller.mouseDragged(mouseY) || clickedGrid || super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button)
	{
		// Otherwise the item that was just picked up would be dropped or placed where the button is released
		boolean handled = scroller.mouseReleased() || clickedGrid;
		clickedGrid = false;
		return handled || super.mouseReleased(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY)
	{
		scroller.mouseScrolled(scrollY);
		return true;
	}
}
