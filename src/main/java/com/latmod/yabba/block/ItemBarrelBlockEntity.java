package com.latmod.yabba.block;

import com.latmod.yabba.YabbaConfig;
import com.latmod.yabba.YabbaRegistry;
import com.latmod.yabba.core.BarrelMath;
import com.latmod.yabba.core.Tier;
import com.latmod.yabba.item.TierUpgradeItem;
import com.latmod.yabba.item.UpgradeItem;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Slot 0 only accepts items and always looks empty, slot 1 only gives items out.
 *
 * @author LatvianModder
 */
public class ItemBarrelBlockEntity extends SkinnedBlockEntity implements IItemHandler
{
	public static final int INPUT_SLOT = 0;
	public static final int OUTPUT_SLOT = 1;

	private static final Logger LOGGER = LogUtils.getLogger();
	private static final int HOPPER_INTERVAL = 9;
	private static final int SMELT_INTERVAL = 401;

	/** Stack size is always 1. Empty when nothing is stored, but locked barrels keep the item while the count is 0. */
	private ItemStack storedItem = ItemStack.EMPTY;
	private int count = 0;
	private List<ItemStack> upgrades = List.of();
	private BarrelSettings settings = BarrelSettings.DEFAULT;
	long lastClick = -1000L;
	private int hopperTimer = 0;
	private int smeltTimer = 0;
	private int lastSignal = 0;
	private LazyOptional<IItemHandler> itemHandler = LazyOptional.of(() -> this);

	public ItemBarrelBlockEntity(BlockPos pos, BlockState state)
	{
		super(YabbaRegistry.ITEM_BARREL_ENTITY.get(), pos, state);
	}

	@Override
	public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side)
	{
		return capability == ForgeCapabilities.ITEM_HANDLER ? itemHandler.cast() : super.getCapability(capability, side);
	}

	@Override
	public void invalidateCaps()
	{
		super.invalidateCaps();
		itemHandler.invalidate();
	}

	@Override
	public void reviveCaps()
	{
		super.reviveCaps();
		itemHandler = LazyOptional.of(() -> this);
	}

	public ItemStack getStoredItem()
	{
		return storedItem;
	}

	public int getCount()
	{
		return count;
	}

	public int getCapacity(ItemStack stack)
	{
		return YabbaConfig.getCapacity(getTier(), stack.getMaxStackSize());
	}

	public BarrelSettings getSettings()
	{
		return settings;
	}

	public void setSettings(BarrelSettings newSettings)
	{
		newSettings = isCreative() ? newSettings.withLocked(false) : newSettings;

		if (!settings.equals(newSettings))
		{
			settings = newSettings;
			setContents(storedItem, count); // Forgets the item if the barrel is empty and no longer locked
			contentsChanged();
		}
	}

	public List<ItemStack> getUpgrades()
	{
		return upgrades;
	}

	public boolean hasUpgrade(ItemLike upgrade)
	{
		return hasUpgrade(upgrades, upgrade.asItem());
	}

	private static boolean hasUpgrade(List<ItemStack> upgrades, Item upgrade)
	{
		for (ItemStack stack : upgrades)
		{
			if (stack.is(upgrade))
			{
				return true;
			}
		}

		return false;
	}

	public boolean isCreative()
	{
		return isCreative(upgrades);
	}

	static boolean isCreative(List<ItemStack> upgrades)
	{
		return hasUpgrade(upgrades, YabbaRegistry.UPGRADE_CREATIVE.get());
	}

	public Tier getTier()
	{
		return getTier(upgrades);
	}

	static Tier getTier(List<ItemStack> upgrades)
	{
		Tier tier = Tier.WOOD;

		for (ItemStack stack : upgrades)
		{
			if (stack.getItem() instanceof TierUpgradeItem item && item.tier.compareTo(tier) > 0)
			{
				tier = item.tier;
			}
		}

		return tier;
	}

	/**
	 * Installs one upgrade from the stack and uses it up.
	 *
	 * @return why the upgrade can't be installed, or null if it was
	 */
	@Nullable
	public Component installUpgrade(ItemStack stack, UpgradeItem item, Player player)
	{
		if (hasUpgrade(item))
		{
			return Component.translatable("yabba.upgrade.error.duplicate");
		}
		else if (upgrades.size() >= BarrelUpgrades.MAX_UPGRADES)
		{
			return Component.translatable("yabba.upgrade.error.full");
		}

		Component error = item.getInstallError(this, player);

		if (error == null)
		{
			List<ItemStack> list = new ArrayList<>(upgrades);
			list.add(stack.copyWithCount(1));
			setUpgrades(list);
			
			if (!player.getAbilities().instabuild)
			{
				stack.shrink(1);
			}

			contentsChanged();
			updateRedstoneConnection();
		}

		return error;
	}

	private void setUpgrades(List<ItemStack> list)
	{
		upgrades = List.copyOf(list);

		if (isCreative())
		{
			settings = settings.withLocked(false);

			if (!storedItem.isEmpty())
			{
				count = 1; // The real count no longer matters
			}
		}
	}

	private void setContents(ItemStack item, int newCount)
	{
		if (item.isEmpty() || newCount <= 0 && !settings.locked())
		{
			storedItem = ItemStack.EMPTY;
			count = 0;
		}
		else
		{
			storedItem = item.copyWithCount(1);
			count = Mth.clamp(newCount, 0, BarrelMath.MAX_ITEMS);
		}
	}

	static void serverTick(Level level, BlockPos pos, BlockState state, ItemBarrelBlockEntity barrel)
	{
		if (barrel.upgrades.isEmpty())
		{
			return;
		}

		if (barrel.hasUpgrade(YabbaRegistry.UPGRADE_HOPPER.get()) && ++barrel.hopperTimer >= HOPPER_INTERVAL)
		{
			barrel.hopperTimer = 0;
			UpgradeActions.moveItems(barrel, level);
		}

		if (barrel.hasUpgrade(YabbaRegistry.UPGRADE_SMELTING.get()) && ++barrel.smeltTimer >= SMELT_INTERVAL)
		{
			barrel.smeltTimer = 0;
			UpgradeActions.smelt(barrel, level);
		}
	}

	/**
	 * The redstone upgrade gives a signal while the barrel isn't empty, unless the settings say something else.
	 */
	int getSignal()
	{
		return hasUpgrade(YabbaRegistry.UPGRADE_REDSTONE_OUT.get()) && settings.redstoneMode().matches(getStackInSlot(OUTPUT_SLOT).getCount(), settings.redstoneCount()) ? 15 : 0;
	}

	private void updateSignal()
	{
		int signal = getSignal();

		if (signal != lastSignal)
		{
			lastSignal = signal;
			level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
		}
	}

	/**
	 * Lets redstone wire connect or disconnect after the upgrades changed or the barrel was placed.
	 * Always tells the neighbors, because the signal of a placed barrel is loaded before they can see it.
	 */
	void updateRedstoneConnection()
	{
		getBlockState().updateNeighbourShapes(level, worldPosition, Block.UPDATE_ALL);
		lastSignal = getSignal();
		level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
	}

	private void contentsChanged()
	{
		dataChanged();

		if (level != null && !level.isClientSide)
		{
			updateSignal();
		}
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);

		if (!storedItem.isEmpty())
		{
			new BarrelContents(storedItem, count).save(tag);
		}

		if (!settings.equals(BarrelSettings.DEFAULT))
		{
			tag.put("Settings", BarrelSettings.CODEC.encodeStart(NbtOps.INSTANCE, settings).getOrThrow(false, LOGGER::error));
		}

		if (!upgrades.isEmpty())
		{
			new BarrelUpgrades(upgrades).save(tag);
		}

		if (smeltTimer > 0)
		{
			tag.putInt("SmeltTimer", smeltTimer);
		}
	}

	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);

		// Before the contents, because only locked barrels remember an item without having any
		settings = !tag.contains("Settings") ? BarrelSettings.DEFAULT : BarrelSettings.CODEC.parse(NbtOps.INSTANCE, tag.get("Settings"))
				.resultOrPartial(error -> LOGGER.warn("Reset settings of the barrel at {}: {}", worldPosition, error))
				.orElse(BarrelSettings.DEFAULT);
		setContents(ItemStack.of(tag.getCompound(BarrelContents.ITEM_KEY)), tag.getInt(BarrelContents.COUNT_KEY));
		setUpgrades(BarrelUpgrades.load(tag).stacks());
		smeltTimer = tag.getInt("SmeltTimer");
		lastSignal = getSignal();
	}

	@Override
	public int getSlots()
	{
		return 2;
	}

	@Override
	public ItemStack getStackInSlot(int slot)
	{
		if (slot != OUTPUT_SLOT || count <= 0)
		{
			return ItemStack.EMPTY;
		}

		return storedItem.copyWithCount(isCreative() ? BarrelMath.MAX_ITEMS / 2 : count);
	}

	@Override
	public int getSlotLimit(int slot)
	{
		return BarrelMath.MAX_ITEMS;
	}

	@Override
	public boolean isItemValid(int slot, ItemStack stack)
	{
		// Filled barrels are rejected because nesting them would let the saved data grow without limit
		return slot == INPUT_SLOT
				&& !stack.isEmpty()
				&& !BarrelContents.isIn(stack)
				&& !YabbaConfig.isInputBlacklisted(stack)
				&& (storedItem.isEmpty() || ItemStack.isSameItemSameTags(storedItem, stack));
	}

	/**
	 * How much of the stack would be stored. Unlike insertItem, this doesn't count items destroyed by the void upgrade.
	 */
	int getAcceptedAmount(ItemStack stack)
	{
		if (!isItemValid(INPUT_SLOT, stack))
		{
			return 0;
		}

		return isCreative() ? stack.getCount() : BarrelMath.insertAmount(count, getCapacity(stack), stack.getCount());
	}

	@Override
	public ItemStack insertItem(int slot, ItemStack stack, boolean simulate)
	{
		if (!isItemValid(slot, stack))
		{
			return stack;
		}
		else if (isCreative())
		{
			return ItemStack.EMPTY;
		}

		int capacity = getCapacity(stack);
		int inserted = BarrelMath.insertAmount(count, capacity, stack.getCount());

		if (inserted > 0 && !simulate)
		{
			setContents(stack, count + inserted);

			if (count >= capacity && getTier().hasInfiniteCapacity() && YabbaConfig.TRANSFORM_STAR_TO_CREATIVE.get())
			{
				transformToCreative();
			}

			contentsChanged();
		}

		if (hasUpgrade(YabbaRegistry.UPGRADE_VOID.get()))
		{
			return ItemStack.EMPTY;
		}

		return inserted <= 0 ? stack : stack.copyWithCount(stack.getCount() - inserted);
	}

	private void transformToCreative()
	{
		List<ItemStack> list = new ArrayList<>(upgrades);
		list.removeIf(stack -> stack.getItem() instanceof TierUpgradeItem);
		list.add(new ItemStack(YabbaRegistry.UPGRADE_CREATIVE.get()));
		setUpgrades(list);
	}

	@Override
	public ItemStack extractItem(int slot, int amount, boolean simulate)
	{
		boolean creative = isCreative() && count > 0;
		int available = creative ? BarrelMath.MAX_ITEMS : count;
		int extracted = slot == OUTPUT_SLOT ? BarrelMath.extractAmount(available, amount, storedItem.getMaxStackSize()) : 0;

		if (extracted <= 0)
		{
			return ItemStack.EMPTY;
		}

		ItemStack stack = storedItem.copyWithCount(extracted);

		if (!simulate && !creative)
		{
			setContents(storedItem, count - extracted);
			contentsChanged();
		}

		return stack;
	}

	void insertFrom(Inventory inventory, int inventorySlot)
	{
		ItemStack stack = inventory.getItem(inventorySlot);
		ItemStack remainder = insertItem(INPUT_SLOT, stack, false);

		if (remainder.getCount() != stack.getCount())
		{
			inventory.setItem(inventorySlot, remainder);
		}
	}

	void insertAllFrom(Inventory inventory)
	{
		if (storedItem.isEmpty())
		{
			return;
		}

		for (int i = 0; i < inventory.items.size(); i++)
		{
			insertFrom(inventory, i);
		}
	}

	void giveTo(Player player, boolean wholeStack)
	{
		ItemStack stack = extractItem(OUTPUT_SLOT, wholeStack ? storedItem.getMaxStackSize() : 1, false);

		if (!stack.isEmpty())
		{
			ItemHandlerHelper.giveItemToPlayer(player, stack, player.getInventory().selected);
		}
	}
}
