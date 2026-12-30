package com.latmod.yabba.client;

import com.latmod.yabba.YabbaRegistry;
import com.latmod.yabba.block.BarrelSkin;
import com.latmod.yabba.block.ItemBarrelBlock;
import com.latmod.yabba.block.ItemBarrelBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Lists the connected barrels. Clicking one opens its settings.
 *
 * @author LatvianModder
 */
class ConnectorScreen extends Screen
{
	private static final ResourceLocation LOCK = ResourceLocation.withDefaultNamespace("container/cartography_table/locked");
	private static final int ROWS = 7;
	private static final int ROW_HEIGHT = 20;
	private static final int LIST_WIDTH = 200;
	private static final int LIST_HEIGHT = ROWS * ROW_HEIGHT;

	private final BlockPos connector;
	private final List<ItemBarrelBlockEntity> barrels;
	private final RowScroller scroller = new RowScroller(ROWS, ROW_HEIGHT);
	private List<ItemBarrelBlockEntity> shownBarrels;
	private EditBox searchBox;
	private int left, top;

	ConnectorScreen(BlockPos connector, List<ItemBarrelBlockEntity> barrels)
	{
		super(Component.translatable("block.yabba.item_barrel_connector.connected", barrels.size()));
		this.connector = connector;
		this.barrels = barrels.stream().sorted(Comparator.comparing(ItemBarrelBlockEntity::isCreative).thenComparing(ItemBarrelBlockEntity::getCount).reversed()).toList();
		shownBarrels = this.barrels;
	}

	@Override
	protected void init()
	{
		left = (width - LIST_WIDTH - RowScroller.WIDTH) / 2;
		top = (height - LIST_HEIGHT) / 2 + 12;
		scroller.setPosition(left + LIST_WIDTH + 2, top);

		String search = searchBox == null ? "" : searchBox.getValue();
		searchBox = new EditBox(font, left, top - 22, LIST_WIDTH, 16, title);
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
		shownBarrels = search.isEmpty() ? barrels : barrels.stream().filter(barrel -> getText(barrel).getString().toLowerCase(Locale.ROOT).contains(search)).toList();
		scroller.setRows(shownBarrels.size());
	}

	private static Component getText(ItemBarrelBlockEntity barrel)
	{
		ItemStack item = barrel.getStoredItem();

		if (item.isEmpty())
		{
			return Component.translatable("lang.yabba.empty").withStyle(ChatFormatting.GRAY);
		}

		return Component.literal(barrel.isCreative() ? "INF " : String.format("%,dx ", barrel.getCount())).append(item.getHoverName());
	}

	private static ItemStack createIcon(ItemBarrelBlockEntity barrel, boolean showBarrel)
	{
		if (!showBarrel && !barrel.getStoredItem().isEmpty())
		{
			return barrel.getStoredItem();
		}

		ItemStack stack = new ItemStack(YabbaRegistry.ITEM_BARREL_ITEM.get());
		barrel.getBlockState().getValue(ItemBarrelBlock.SHAPE).applyToItem(stack);
		BarrelSkin.applyToItem(stack, barrel.getSkin());
		return stack;
	}

	private int getIndexAt(double mouseX, double mouseY)
	{
		if (mouseX < left || mouseY < top || mouseX >= left + LIST_WIDTH || mouseY >= top + LIST_HEIGHT)
		{
			return -1;
		}

		int index = (int) (mouseY - top) / ROW_HEIGHT + scroller.getFirstRow();
		return index < shownBarrels.size() ? index : -1;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
	{
		super.render(graphics, mouseX, mouseY, partialTick);
		graphics.drawCenteredString(font, title, width / 2, top - 36, 0xFFFFFF);
		graphics.fill(left - 2, top - 2, left + LIST_WIDTH + RowScroller.WIDTH + 4, top + LIST_HEIGHT + 2, 0xA0000000);

		int hovered = getIndexAt(mouseX, mouseY);
		int first = scroller.getFirstRow();

		for (int i = first; i < Math.min(first + ROWS, shownBarrels.size()); i++)
		{
			ItemBarrelBlockEntity barrel = shownBarrels.get(i);
			int y = top + (i - first) * ROW_HEIGHT;

			if (i == hovered)
			{
				graphics.fill(left, y, left + LIST_WIDTH, y + ROW_HEIGHT, 0x60FFFFFF);
			}

			graphics.renderItem(createIcon(barrel, hasShiftDown()), left + 2, y + 2);
			graphics.drawString(font, font.plainSubstrByWidth(getText(barrel).getString(), LIST_WIDTH - 40), left + 24, y + 6, barrel.getStoredItem().isEmpty() ? 0xA0A0A0 : 0xFFFFFF);

			if (barrel.getSettings().locked())
			{
				graphics.blitSprite(LOCK, left + LIST_WIDTH - 13, y + 3, 10, 14);
			}
		}

		scroller.render(graphics);

		if (hovered != -1 && hasShiftDown())
		{
			graphics.renderTooltip(font, Component.literal("[" + shownBarrels.get(hovered).getBlockPos().toShortString() + "]"), mouseX, mouseY);
		}
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button)
	{
		int index = button == 0 ? getIndexAt(mouseX, mouseY) : -1;

		if (index != -1 && !shownBarrels.get(index).isRemoved())
		{
			minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1F));
			minecraft.setScreen(new BarrelSettingsScreen(shownBarrels.get(index), this, connector));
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
