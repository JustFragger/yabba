package com.latmod.yabba.client;

import com.latmod.yabba.YabbaRegistry;
import com.latmod.yabba.block.BarrelShape;
import com.latmod.yabba.block.BarrelSkin;
import com.latmod.yabba.net.SelectSkinPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * @author LatvianModder
 */
class SelectSkinScreen extends Screen
{
	private static final int COLUMNS = 10;
	private static final int ROWS = 7;
	private static final int CELL = 20;
	private static final int GRID_WIDTH = COLUMNS * CELL;
	private static final int GRID_HEIGHT = ROWS * CELL;
	private static final int SCROLLBAR_WIDTH = 6;

	private record Entry(ResourceLocation skin, Component name, ItemStack icon, String searchText)
	{
	}

	private final List<Entry> allSkins = new ArrayList<>();
	private List<Entry> shownSkins = allSkins;
	private EditBox searchBox;
	private int left, top;
	private int scrolledRows = 0;
	private boolean draggingScrollbar = false;

	SelectSkinScreen()
	{
		super(YabbaRegistry.PAINTER.get().getDescription());

		for (ResourceLocation skin : BarrelSkin.getSelectableSkins())
		{
			Component name = BarrelSkin.getDisplayName(skin);
			ItemStack icon = new ItemStack(YabbaRegistry.DECORATIVE_BLOCK_ITEM.get());
			BarrelShape.BLOCK.applyToItem(icon);
			BarrelSkin.applyToItem(icon, skin);
			allSkins.add(new Entry(skin, name, icon, name.getString().toLowerCase(Locale.ROOT) + " " + skin));
		}
	}

	@Override
	protected void init()
	{
		left = (width - GRID_WIDTH - SCROLLBAR_WIDTH) / 2;
		top = (height - GRID_HEIGHT) / 2 + 12;

		String search = searchBox == null ? "" : searchBox.getValue();
		searchBox = new EditBox(font, left, top - 22, GRID_WIDTH, 16, title);
		searchBox.setHint(Component.translatable("gui.recipebook.search_hint"));
		searchBox.setValue(search);
		searchBox.setResponder(text -> updateSearch());
		addRenderableWidget(searchBox);
		setInitialFocus(searchBox);
		updateSearch();
	}

	private void updateSearch()
	{
		String search = searchBox.getValue().toLowerCase(Locale.ROOT).trim();
		shownSkins = search.isEmpty() ? allSkins : allSkins.stream().filter(entry -> entry.searchText.contains(search)).toList();
		scrollTo(0);
	}

	private int getMaxScroll()
	{
		return Math.max(0, Mth.positiveCeilDiv(shownSkins.size(), COLUMNS) - ROWS);
	}

	private void scrollTo(int row)
	{
		scrolledRows = Mth.clamp(row, 0, getMaxScroll());
	}

	private int getIndexAt(double mouseX, double mouseY)
	{
		if (mouseX < left || mouseY < top || mouseX >= left + GRID_WIDTH || mouseY >= top + GRID_HEIGHT)
		{
			return -1;
		}

		int index = ((int) (mouseY - top) / CELL + scrolledRows) * COLUMNS + (int) (mouseX - left) / CELL;
		return index < shownSkins.size() ? index : -1;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
	{
		super.render(graphics, mouseX, mouseY, partialTick);
		graphics.drawCenteredString(font, title, width / 2, top - 36, 0xFFFFFF);
		graphics.fill(left - 2, top - 2, left + GRID_WIDTH + SCROLLBAR_WIDTH + 4, top + GRID_HEIGHT + 2, 0xA0000000);

		ResourceLocation selected = minecraft.player == null ? BarrelSkin.DEFAULT : BarrelSkin.ofItem(minecraft.player.getMainHandItem());
		int hovered = getIndexAt(mouseX, mouseY);
		int first = scrolledRows * COLUMNS;

		for (int i = first; i < Math.min(first + ROWS * COLUMNS, shownSkins.size()); i++)
		{
			Entry entry = shownSkins.get(i);
			int x = left + (i - first) % COLUMNS * CELL;
			int y = top + (i - first) / COLUMNS * CELL;

			if (i == hovered)
			{
				graphics.fill(x, y, x + CELL, y + CELL, 0x60FFFFFF);
			}

			graphics.renderItem(entry.icon, x + 2, y + 2);

			if (entry.skin.equals(selected))
			{
				graphics.renderOutline(x, y, CELL, CELL, 0xFF5BF77F);
			}
		}

		if (getMaxScroll() > 0)
		{
			int x = left + GRID_WIDTH + 2;
			int barHeight = Math.max(12, GRID_HEIGHT * ROWS / (ROWS + getMaxScroll()));
			int y = top + (GRID_HEIGHT - barHeight) * scrolledRows / getMaxScroll();
			graphics.fill(x, top, x + SCROLLBAR_WIDTH, top + GRID_HEIGHT, 0xFF202020);
			graphics.fill(x, y, x + SCROLLBAR_WIDTH, y + barHeight, 0xFFA0A0A0);
		}

		if (hovered != -1)
		{
			graphics.renderTooltip(font, shownSkins.get(hovered).name, mouseX, mouseY);
		}
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button)
	{
		int index = button == 0 ? getIndexAt(mouseX, mouseY) : -1;

		if (index != -1)
		{
			minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1F));
			PacketDistributor.sendToServer(new SelectSkinPayload(shownSkins.get(index).skin));
			onClose();
			return true;
		}

		int scrollbarX = left + GRID_WIDTH + 2;

		if (button == 0 && mouseX >= scrollbarX && mouseX < scrollbarX + SCROLLBAR_WIDTH && mouseY >= top && mouseY < top + GRID_HEIGHT)
		{
			draggingScrollbar = true;
			dragScrollbar(mouseY);
			return true;
		}

		return super.mouseClicked(mouseX, mouseY, button);
	}

	private void dragScrollbar(double mouseY)
	{
		scrollTo((int) Math.round((mouseY - top) / GRID_HEIGHT * getMaxScroll()));
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY)
	{
		if (draggingScrollbar)
		{
			dragScrollbar(mouseY);
			return true;
		}

		return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button)
	{
		draggingScrollbar = false;
		return super.mouseReleased(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY)
	{
		scrollTo(scrolledRows - (int) Math.signum(scrollY));
		return true;
	}

	@Override
	public boolean isPauseScreen()
	{
		return false;
	}
}
