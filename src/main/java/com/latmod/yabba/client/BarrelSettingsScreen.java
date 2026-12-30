package com.latmod.yabba.client;

import com.latmod.yabba.YabbaRegistry;
import com.latmod.yabba.block.BarrelSettings;
import com.latmod.yabba.block.ItemBarrelBlockEntity;
import com.latmod.yabba.core.BarrelMath;
import com.latmod.yabba.core.RedstoneMode;
import com.latmod.yabba.net.SetBarrelSettingsPayload;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Changes are sent to the server when the screen is closed.
 *
 * @author LatvianModder
 */
class BarrelSettingsScreen extends Screen
{
	private static final int WIDGET_WIDTH = 150;
	private static final int WIDGET_HEIGHT = 20;
	private static final int SPACING = 4;
	private static final int ROW_HEIGHT = WIDGET_HEIGHT + SPACING;
	private static final int HEADER_HEIGHT = 14;
	private static final int COUNT_BOX_WIDTH = 90;

	private final ItemBarrelBlockEntity barrel;
	@Nullable
	private final Screen parent;
	@Nullable
	private final BlockPos connector;
	private final boolean creative;
	private final boolean hopper;
	private final boolean redstone;

	private boolean locked;
	private boolean alwaysDisplay;
	private boolean displayBar;
	private boolean hopperUp;
	private boolean hopperDown;
	private boolean hopperCollect;
	private RedstoneMode redstoneMode;
	private int redstoneCount;

	private int nextWidget;
	private int top;

	BarrelSettingsScreen(ItemBarrelBlockEntity barrel)
	{
		this(barrel, null, null);
	}

	/**
	 * @param parent    shown again after closing
	 * @param connector the connector this was opened from
	 */
	BarrelSettingsScreen(ItemBarrelBlockEntity barrel, @Nullable Screen parent, @Nullable BlockPos connector)
	{
		super(Component.translatable("barrel_config.title"));
		this.barrel = barrel;
		this.parent = parent;
		this.connector = connector;
		creative = barrel.isCreative();
		hopper = barrel.hasUpgrade(YabbaRegistry.UPGRADE_HOPPER);
		redstone = barrel.hasUpgrade(YabbaRegistry.UPGRADE_REDSTONE_OUT);

		BarrelSettings settings = barrel.getSettings();
		locked = settings.locked();
		alwaysDisplay = settings.alwaysDisplay();
		displayBar = settings.displayBar();
		hopperUp = settings.hopperUp();
		hopperDown = settings.hopperDown();
		hopperCollect = settings.hopperCollect();
		redstoneMode = settings.redstoneMode();
		redstoneCount = settings.redstoneCount();
	}

	@Override
	protected void init()
	{
		int contentHeight = HEADER_HEIGHT + (creative ? 1 : 2) * ROW_HEIGHT + (hopper ? HEADER_HEIGHT + 2 * ROW_HEIGHT : 0) + (redstone ? HEADER_HEIGHT + ROW_HEIGHT : 0) + SPACING + WIDGET_HEIGHT;
		top = Math.max(SPACING, (height - contentHeight) / 2);
		nextWidget = 0;

		addHeader(title);

		if (!creative)
		{
			addToggle("barrel_config.locked", "barrel_config.locked.info", locked, value -> locked = value);
		}

		addToggle("yabba_client.general.always_display_data", "barrel_config.always_display_data.info", alwaysDisplay, value -> alwaysDisplay = value);
		addToggle("yabba_client.general.display_bar", "barrel_config.display_bar.info", displayBar, value -> displayBar = value);

		if (hopper)
		{
			addHeader(YabbaRegistry.UPGRADE_HOPPER.get().getDescription());
			addToggle("barrel_config.hopper.up", "barrel_config.hopper.up.info", hopperUp, value -> hopperUp = value);
			addToggle("barrel_config.hopper.down", "barrel_config.hopper.down.info", hopperDown, value -> hopperDown = value);
			addToggle("barrel_config.hopper.collect", "barrel_config.hopper.collect.info", hopperCollect, value -> hopperCollect = value);
		}

		if (redstone)
		{
			addHeader(YabbaRegistry.UPGRADE_REDSTONE_OUT.get().getDescription());
			addRedstoneWidgets();
		}

		startRow();
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
				.bounds((width - WIDGET_WIDTH) / 2, top + SPACING, WIDGET_WIDTH, WIDGET_HEIGHT)
				.build());
	}

	/**
	 * Moves to the next row, unless the current one is still empty.
	 */
	private void startRow()
	{
		if (nextWidget > 0)
		{
			nextWidget = 0;
			top += ROW_HEIGHT;
		}
	}

	private void addHeader(Component text)
	{
		startRow();
		addRenderableOnly(new StringWidget(width / 2 - WIDGET_WIDTH, top, WIDGET_WIDTH * 2, 9, text, font));
		top += HEADER_HEIGHT;
	}

	/**
	 * @return where the next widget goes, with two in each row
	 */
	private int nextX()
	{
		if (nextWidget == 2)
		{
			startRow();
		}

		return nextWidget++ == 0 ? width / 2 - WIDGET_WIDTH - SPACING / 2 : width / 2 + SPACING / 2;
	}

	private void addToggle(String name, String info, boolean value, Consumer<Boolean> setter)
	{
		int x = nextX();
		Tooltip tooltip = Tooltip.create(Component.translatable(info));
		addRenderableWidget(CycleButton.onOffBuilder(value)
				.withTooltip(v -> tooltip)
				.create(x, top, WIDGET_WIDTH, WIDGET_HEIGHT, Component.translatable(name), (button, v) -> setter.accept(v)));
	}

	private void addRedstoneWidgets()
	{
		int x = nextX();
		Tooltip tooltip = Tooltip.create(Component.translatable("barrel_config.redstone.mode.info"));
		addRenderableWidget(CycleButton.<RedstoneMode>builder(mode -> Component.literal(mode.symbol))
				.withValues(RedstoneMode.values())
				.withInitialValue(redstoneMode)
				.withTooltip(mode -> tooltip)
				.create(x, top, WIDGET_WIDTH, WIDGET_HEIGHT, Component.translatable("barrel_config.redstone.mode"), (button, mode) -> redstoneMode = mode));

		x = nextX();
		Component countText = Component.translatable("barrel_config.redstone.count");
		addRenderableOnly(new StringWidget(x, top, WIDGET_WIDTH - COUNT_BOX_WIDTH, WIDGET_HEIGHT, countText, font));
		EditBox box = new EditBox(font, x + WIDGET_WIDTH - COUNT_BOX_WIDTH, top, COUNT_BOX_WIDTH, WIDGET_HEIGHT, countText);
		box.setMaxLength(10);
		box.setFilter(text -> text.chars().allMatch(c -> c >= '0' && c <= '9'));
		box.setValue(Integer.toString(redstoneCount));
		box.setResponder(text -> {
			if (!text.isEmpty())
			{
				redstoneCount = (int) Math.min(Long.parseLong(text), BarrelMath.MAX_ITEMS);
			}
		});
		addRenderableWidget(box);
	}

	@Override
	public void tick()
	{
		if (barrel.isRemoved())
		{
			minecraft.setScreen(parent);
		}
	}

	@Override
	public void onClose()
	{
		BarrelSettings settings = new BarrelSettings(locked, alwaysDisplay, displayBar, hopperUp, hopperDown, hopperCollect, redstoneMode, redstoneCount);

		if (!settings.equals(barrel.getSettings()))
		{
			PacketDistributor.sendToServer(new SetBarrelSettingsPayload(barrel.getBlockPos(), Optional.ofNullable(connector), settings));
		}

		minecraft.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen()
	{
		return false;
	}
}
