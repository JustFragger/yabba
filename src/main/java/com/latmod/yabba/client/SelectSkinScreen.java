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

	private record Entry(ResourceLocation skin, Component name, ItemStack icon, String searchText)
	{
	}

	private final RowScroller scroller = new RowScroller(ROWS, CELL);
	private final List<Entry> allSkins = new ArrayList<>();
	private List<Entry> shownSkins = allSkins;
	private EditBox searchBox;
	private int left, top;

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
		left = (width - GRID_WIDTH - RowScroller.WIDTH) / 2;
		top = (height - GRID_HEIGHT) / 2 + 12;
		scroller.setPosition(left + GRID_WIDTH + 2, top);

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
		scroller.setRows(Mth.positiveCeilDiv(shownSkins.size(), COLUMNS));
		scroller.scrollTo(0);
	}

	private int getIndexAt(double mouseX, double mouseY)
	{
		if (mouseX < left || mouseY < top || mouseX >= left + GRID_WIDTH || mouseY >= top + GRID_HEIGHT)
		{
			return -1;
		}

		int index = ((int) (mouseY - top) / CELL + scroller.getFirstRow()) * COLUMNS + (int) (mouseX - left) / CELL;
		return index < shownSkins.size() ? index : -1;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
	{
		super.render(graphics, mouseX, mouseY, partialTick);
		graphics.drawCenteredString(font, title, width / 2, top - 36, 0xFFFFFF);
		graphics.fill(left - 2, top - 2, left + GRID_WIDTH + RowScroller.WIDTH + 4, top + GRID_HEIGHT + 2, 0xA0000000);

		ResourceLocation selected = minecraft.player == null ? BarrelSkin.DEFAULT : BarrelSkin.ofItem(minecraft.player.getMainHandItem());
		int hovered = getIndexAt(mouseX, mouseY);
		int first = scroller.getFirstRow() * COLUMNS;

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

		scroller.render(graphics);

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

		return scroller.mouseClicked(mouseX, mouseY, button) || super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY)
	{
		return scroller.mouseDragged(mouseY) || super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button)
	{
		return scroller.mouseReleased() || super.mouseReleased(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY)
	{
		scroller.mouseScrolled(scrollY);
		return true;
	}

	@Override
	public boolean isPauseScreen()
	{
		return false;
	}
}
