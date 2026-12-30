package com.latmod.yabba.test;

import com.latmod.yabba.Yabba;
import com.latmod.yabba.YabbaRegistry;
import com.latmod.yabba.block.AntibarrelBlockEntity;
import com.latmod.yabba.block.AntibarrelContents;
import com.latmod.yabba.block.AntibarrelStorage;
import com.latmod.yabba.block.BarrelSettings;
import com.latmod.yabba.block.ItemBarrelBlockEntity;
import com.latmod.yabba.block.ItemBarrelConnectorBlockEntity;
import com.latmod.yabba.core.BarrelMath;
import com.latmod.yabba.item.UpgradeItem;
import com.latmod.yabba.menu.AntibarrelMenu;
import com.latmod.yabba.net.AntibarrelClickPayload;
import com.latmod.yabba.net.SetBarrelSettingsPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@GameTestHolder(Yabba.MOD_ID)
@PrefixGameTestTemplate(false)
public class StorageTests
{
	private static final BlockPos POS = new BlockPos(2, 2, 2);

	private static ItemStack sword(int damage)
	{
		ItemStack stack = new ItemStack(Items.DIAMOND_SWORD);
		stack.setDamageValue(damage);
		return stack;
	}

	private static AntibarrelBlockEntity placeAntibarrel(GameTestHelper helper)
	{
		helper.setBlock(POS, YabbaRegistry.ANTIBARREL.get());
		return helper.getBlockEntity(POS);
	}

	private static boolean insert(AntibarrelStorage storage, ItemStack stack)
	{
		return storage.insertItem(0, stack, false).isEmpty();
	}

	private static ItemStack breakBlock(GameTestHelper helper)
	{
		helper.getLevel().destroyBlock(helper.absolutePos(POS), true);
		List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(POS)).inflate(2));
		helper.assertValueEqual(drops.size(), 1, "dropped stacks");
		ItemStack stack = drops.get(0).getItem().copy();
		drops.get(0).discard();
		return stack;
	}

	@GameTest(template = "empty")
	public static void antibarrelOnlyTakesUnstackableItems(GameTestHelper helper)
	{
		AntibarrelStorage storage = placeAntibarrel(helper).getStorage();
		helper.assertTrue(insert(storage, sword(0)) && insert(storage, sword(0)) && insert(storage, sword(5)), "swords were rejected");
		helper.assertValueEqual(storage.getTypes(), 2, "types");
		helper.assertValueEqual(storage.getCount(sword(0)), 2, "new swords");
		helper.assertValueEqual(storage.getStackInSlot(0).getCount(), 0, "input slot");
		helper.assertFalse(insert(storage, new ItemStack(Items.COBBLESTONE)), "cobblestone was accepted");
		helper.assertFalse(insert(storage, new ItemStack(Items.ENDER_PEARL)), "ender pearl was accepted");

		ItemStack simulated = storage.insertItem(0, new ItemStack(Items.SHIELD), true);
		helper.assertTrue(simulated.isEmpty() && storage.getTypes() == 2, "simulating changed the contents");
		helper.assertValueEqual(storage.extractItem(1, 64, true).getCount(), 1, "simulated extraction");
		helper.assertValueEqual(storage.extractItem(1, 64, false).getCount(), 1, "extraction");
		helper.assertValueEqual(storage.extractItem(1, 64, false).getCount(), 1, "second extraction");
		helper.assertValueEqual(storage.getTypes(), 1, "types after taking all new swords");
		helper.assertTrue(storage.extractItem(2, 1, false).isEmpty() && storage.getStackInSlot(7).isEmpty(), "slot past the end");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void filledContainersCannotBeNested(GameTestHelper helper)
	{
		AntibarrelBlockEntity antibarrel = placeAntibarrel(helper);
		ItemStack shulker = new ItemStack(Items.SHULKER_BOX);
		helper.assertTrue(insert(antibarrel.getStorage(), shulker), "empty shulker box was rejected");
		shulker.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIRT))));
		helper.assertFalse(insert(antibarrel.getStorage(), shulker), "filled shulker box was accepted");

		ItemStack filled = breakBlock(helper);
		helper.assertValueEqual(filled.getMaxStackSize(), 1, "stack size of a filled Antibarrel");
		helper.assertValueEqual(new ItemStack(YabbaRegistry.ANTIBARREL_ITEM.get()).getMaxStackSize(), 16, "stack size of an empty Antibarrel");
		helper.assertFalse(insert(placeAntibarrel(helper).getStorage(), filled), "filled Antibarrel was accepted by an Antibarrel");
		helper.assertFalse(filled.canFitInsideContainerItems(), "filled Antibarrel fits in shulker boxes");
		helper.setBlock(POS, YabbaRegistry.ITEM_BARREL.get());
		ItemBarrelBlockEntity barrel = helper.getBlockEntity(POS);
		helper.assertValueEqual(barrel.insertItem(0, filled, false).getCount(), 1, "filled Antibarrels left after inserting into a barrel");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void antibarrelKeepsItemsWhenBrokenAndSaved(GameTestHelper helper)
	{
		var registries = helper.getLevel().registryAccess();
		AntibarrelBlockEntity antibarrel = placeAntibarrel(helper);
		antibarrel.getStorage().setCount(sword(3), 1500);

		for (int i = 0; i < 300; i++)
		{
			insert(antibarrel.getStorage(), new ItemStack(Items.BOW).copyWithCount(1));
			ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
			pick.setDamageValue(i % 250);
			insert(antibarrel.getStorage(), pick);
		}

		AntibarrelContents contents = antibarrel.getStorage().getContents();
		helper.assertValueEqual(contents.getItemCount(), 2100L, "total items");
		AntibarrelBlockEntity copy = new AntibarrelBlockEntity(antibarrel.getBlockPos(), antibarrel.getBlockState());
		copy.loadWithComponents(antibarrel.saveWithFullMetadata(registries), registries);
		helper.assertValueEqual(copy.getStorage().getContents(), contents, "loaded contents");

		ItemStack drop = breakBlock(helper);
		drop = ItemStack.parseOptional(registries, (CompoundTag) drop.save(registries));
		helper.setBlock(POS.below(), Blocks.STONE);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BlockPos floor = helper.absolutePos(POS.below());
		YabbaRegistry.ANTIBARREL_ITEM.get().place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, drop, new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false)));
		AntibarrelBlockEntity placed = helper.getBlockEntity(POS);
		helper.assertValueEqual(placed.getStorage().getContents(), contents, "contents after placing");

		placed.getStorage().setContents(AntibarrelContents.EMPTY);
		helper.assertTrue(ItemStack.isSameItemSameComponents(breakBlock(helper), new ItemStack(YabbaRegistry.ANTIBARREL_ITEM.get())), "emptied Antibarrel has extra data");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void itemsOfRemovedModsDoNotDeleteTheRest(GameTestHelper helper)
	{
		var registries = helper.getLevel().registryAccess();
		AntibarrelBlockEntity antibarrel = placeAntibarrel(helper);
		insert(antibarrel.getStorage(), sword(1));
		insert(antibarrel.getStorage(), new ItemStack(Items.SHIELD));
		insert(antibarrel.getStorage(), sword(2));

		CompoundTag block = antibarrel.saveWithFullMetadata(registries);
		CompoundTag item = (CompoundTag) breakBlock(helper).save(registries);
		block.getList("Items", Tag.TAG_COMPOUND).getCompound(1).getCompound("item").putString("id", "removed_mod:shield");
		item.getCompound("components").getList("yabba:antibarrel_contents", Tag.TAG_COMPOUND).getCompound(1).getCompound("item").putString("id", "removed_mod:shield");

		AntibarrelBlockEntity copy = new AntibarrelBlockEntity(antibarrel.getBlockPos(), antibarrel.getBlockState());
		copy.loadWithComponents(block, registries);
		helper.assertValueEqual(copy.getStorage().getTypes(), 2, "types in the loaded block");
		AntibarrelContents loaded = ItemStack.parseOptional(registries, item).get(YabbaRegistry.ANTIBARREL_CONTENTS);
		helper.assertTrue(loaded != null && loaded.entries().size() == 2, "contents of the loaded item: " + loaded);
		helper.succeed();
	}

	@GameTest(template = "empty", timeoutTicks = 120)
	public static void hoppersFillAndEmptyAntibarrels(GameTestHelper helper)
	{
		helper.setBlock(POS.below(), Blocks.HOPPER);
		AntibarrelStorage storage = placeAntibarrel(helper).getStorage();
		helper.setBlock(POS.above(), Blocks.HOPPER);
		HopperBlockEntity above = helper.getBlockEntity(POS.above());
		HopperBlockEntity below = helper.getBlockEntity(POS.below());
		above.setItem(0, new ItemStack(Items.DIRT, 3));
		above.setItem(1, sword(1));
		above.setItem(2, sword(1));
		above.setItem(3, sword(2));

		helper.onEachTick(() -> helper.assertValueEqual(above.countItem(Items.DIAMOND_SWORD) + below.countItem(Items.DIAMOND_SWORD) + (int) storage.getContents().getItemCount(), 3, "total swords"));
		helper.runAfterDelay(100, () -> {
			helper.assertValueEqual(below.countItem(Items.DIAMOND_SWORD), 3, "swords below");
			helper.assertValueEqual(above.countItem(Items.DIRT), 3, "dirt above");
			helper.succeed();
		});
	}

	@GameTest(template = "empty")
	public static void antibarrelMenuMovesItems(GameTestHelper helper)
	{
		AntibarrelBlockEntity antibarrel = placeAntibarrel(helper);
		AntibarrelStorage storage = antibarrel.getStorage();
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.moveTo(Vec3.atCenterOf(antibarrel.getBlockPos()).add(1.5, 0, 0));
		player.getInventory().setItem(0, sword(1));
		player.getInventory().setItem(9, sword(1));
		player.getInventory().setItem(10, new ItemStack(Items.DIRT, 5));
		AntibarrelMenu menu = new AntibarrelMenu(5, player.getInventory(), antibarrel);
		player.containerMenu = menu;

		menu.quickMoveStack(player, 0);
		menu.quickMoveStack(player, 1);
		menu.quickMoveStack(player, 27);
		helper.assertValueEqual(storage.getCount(sword(1)), 2, "swords after shift-clicking");
		helper.assertValueEqual(player.getInventory().countItem(Items.DIAMOND_SWORD), 0, "swords left in inventory");
		helper.assertValueEqual(player.getInventory().countItem(Items.DIRT), 5, "dirt left in inventory");

		new AntibarrelClickPayload(4, sword(1), false).handle(player);
		helper.assertTrue(menu.getCarried().isEmpty(), "wrong container was accepted");
		new AntibarrelClickPayload(5, sword(9), false).handle(player);
		helper.assertTrue(menu.getCarried().isEmpty(), "got an item that isn't stored");
		new AntibarrelClickPayload(5, sword(1), false).handle(player);
		new AntibarrelClickPayload(5, sword(1), false).handle(player);
		helper.assertTrue(ItemStack.matches(menu.getCarried(), sword(1)) && storage.getCount(sword(1)) == 1, "taking an item with the cursor");
		new AntibarrelClickPayload(5, ItemStack.EMPTY, false).handle(player);
		helper.assertTrue(menu.getCarried().isEmpty() && storage.getCount(sword(1)) == 2, "storing the carried item");

		menu.setCarried(new ItemStack(Items.DIRT, 7));
		new AntibarrelClickPayload(5, ItemStack.EMPTY, false).handle(player);
		helper.assertValueEqual(menu.getCarried().getCount(), 7, "carried dirt");
		menu.setCarried(ItemStack.EMPTY);

		new AntibarrelClickPayload(5, sword(1), true).handle(player);
		helper.assertTrue(player.getInventory().countItem(Items.DIAMOND_SWORD) == 1 && storage.getCount(sword(1)) == 1, "taking an item into the inventory");

		for (GameType mode : List.of(GameType.SURVIVAL, GameType.CREATIVE))
		{
			Player full = helper.makeMockPlayer(mode);
			full.moveTo(player.position());
			full.getInventory().items.replaceAll(stack -> new ItemStack(Items.DIRT, 64));
			AntibarrelMenu fullMenu = new AntibarrelMenu(6, full.getInventory(), antibarrel);
			full.containerMenu = fullMenu;
			new AntibarrelClickPayload(6, sword(1), true).handle(full);
			helper.assertValueEqual(storage.getCount(sword(1)), 1, "swords after clicking with a full inventory in " + mode);
		}

		player.moveTo(player.position().add(30, 0, 0));
		new AntibarrelClickPayload(5, sword(1), false).handle(player);
		helper.assertTrue(menu.getCarried().isEmpty(), "took an item from far away");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void antibarrelMenuOnlySendsChanges(GameTestHelper helper)
	{
		AntibarrelBlockEntity antibarrel = placeAntibarrel(helper);
		AntibarrelStorage storage = antibarrel.getStorage();
		AntibarrelStorage client = new AntibarrelStorage(() -> {});
		insert(storage, sword(1));
		insert(storage, sword(2));
		AntibarrelMenu menu = new AntibarrelMenu(5, helper.makeMockPlayer(GameType.SURVIVAL).getInventory(), antibarrel);
		int[] expected = {2, 0, 1, 2};

		for (int i = 0; i < expected.length; i++)
		{
			if (i == 2)
			{
				insert(storage, sword(1));
			}
			else if (i == 3)
			{
				storage.extract(sword(2), false);
				insert(storage, sword(3));
			}

			List<AntibarrelContents.Entry> changes = menu.collectChanges();
			helper.assertValueEqual(changes.size(), expected[i], "changes in step " + i);
			changes.forEach(entry -> client.setCount(entry.item(), entry.count()));
			helper.assertValueEqual(client.getTypes(), storage.getTypes(), "types on the client in step " + i);
			storage.getContents().entries().forEach(entry -> helper.assertValueEqual(client.getCount(entry.item()), entry.count(), "count on the client"));
		}

		helper.succeed();
	}

	private static ItemBarrelBlockEntity placeBarrel(GameTestHelper helper, BlockPos pos, Item item, int count)
	{
		helper.setBlock(pos, YabbaRegistry.ITEM_BARREL.get());
		ItemBarrelBlockEntity barrel = helper.getBlockEntity(pos);

		if (count > 0)
		{
			barrel.insertItem(0, new ItemStack(item).copyWithCount(count), false);
		}

		return barrel;
	}

	private static ItemBarrelConnectorBlockEntity placeConnector(GameTestHelper helper)
	{
		helper.setBlock(POS, YabbaRegistry.ITEM_BARREL_CONNECTOR.get());
		return helper.getBlockEntity(POS);
	}

	private static void install(GameTestHelper helper, ItemBarrelBlockEntity barrel, Item upgrade)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack stack = new ItemStack(upgrade);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		helper.assertTrue(barrel.installUpgrade(stack, (UpgradeItem) upgrade, player) == null, upgrade + " was not installed");
	}

	@GameTest(template = "empty", timeoutTicks = 60)
	public static void connectorFindsConnectedBarrels(GameTestHelper helper)
	{
		ItemBarrelConnectorBlockEntity connector = placeConnector(helper);
		ItemBarrelBlockEntity first = placeBarrel(helper, POS.east(), Items.DIRT, 5);
		ItemBarrelBlockEntity second = placeBarrel(helper, POS.east(2), Items.STONE, 6);
		ItemBarrelBlockEntity corner = placeBarrel(helper, POS.east(2).above(), Items.SAND, 7);
		placeBarrel(helper, POS.west(2), Items.GRAVEL, 8); // Not connected
		connector.refresh();
		helper.assertValueEqual(connector.getBarrels(), List.of(first, second, corner), "barrels, closest first");
		helper.assertValueEqual(connector.getSlots(), 4, "slots");
		helper.assertTrue(connector.getStackInSlot(2).is(Items.STONE) && connector.getStackInSlot(0).isEmpty(), "slot contents");
		helper.assertValueEqual(connector.extractItem(3, 64, false).getCount(), 7, "extracted sand");
		helper.assertTrue(connector.extractItem(4, 1, false).isEmpty(), "slot past the end");

		helper.setBlock(POS.east(2), Blocks.AIR);
		helper.assertValueEqual(connector.getBarrels(), List.of(first), "barrels after removing the middle one");
		ItemBarrelBlockEntity added = placeBarrel(helper, POS.above(), Items.CLAY, 1);

		helper.runAfterDelay(25, () -> {
			helper.assertValueEqual(connector.getBarrels().size(), 2, "barrels a second after adding one");
			helper.assertTrue(connector.getBarrels().contains(added), "new barrel wasn't found");
			helper.succeed();
		});
	}

	@GameTest(template = "empty")
	public static void connectorSortsItems(GameTestHelper helper)
	{
		ItemBarrelConnectorBlockEntity connector = placeConnector(helper);
		ItemBarrelBlockEntity empty = placeBarrel(helper, POS.east(), Items.AIR, 0);
		ItemBarrelBlockEntity dirt = placeBarrel(helper, POS.east(2), Items.DIRT, 4090);
		connector.refresh();

		helper.assertTrue(connector.insertItem(0, new ItemStack(Items.DIRT, 10), true).isEmpty(), "simulated insertion");
		helper.assertTrue(dirt.getCount() == 4090 && empty.getCount() == 0, "simulating changed the barrels");
		helper.assertTrue(connector.insertItem(0, new ItemStack(Items.DIRT, 10), false).isEmpty(), "insertion");
		helper.assertValueEqual(dirt.getCount(), 4096, "dirt in the matching barrel");
		helper.assertValueEqual(empty.getCount(), 4, "dirt in the empty barrel");
		helper.assertValueEqual(connector.insertItem(0, new ItemStack(Items.STONE, 10), false).getCount(), 10, "stone left when no barrel is free");
		helper.assertFalse(connector.isItemValid(0, new ItemStack(Items.STONE)), "stone is valid");
		helper.assertTrue(connector.isItemValid(0, new ItemStack(Items.DIRT)), "dirt isn't valid");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void connectorVoidsOnlyWhatDoesNotFit(GameTestHelper helper)
	{
		ItemBarrelConnectorBlockEntity connector = placeConnector(helper);
		ItemBarrelBlockEntity voiding = placeBarrel(helper, POS.east(), Items.DIRT, 4096);
		install(helper, voiding, YabbaRegistry.UPGRADE_VOID.get());
		ItemBarrelBlockEntity other = placeBarrel(helper, POS.west(), Items.DIRT, 4090);
		ItemBarrelBlockEntity empty = placeBarrel(helper, POS.above(), Items.AIR, 0);
		connector.refresh();

		helper.assertTrue(connector.insertItem(0, new ItemStack(Items.DIRT, 5), false).isEmpty(), "first insertion");
		helper.assertValueEqual(other.getCount(), 4095, "dirt in the barrel with space");
		helper.assertTrue(connector.insertItem(0, new ItemStack(Items.DIRT, 5), false).isEmpty(), "second insertion");
		helper.assertValueEqual(other.getCount(), 4096, "dirt in the full barrel");
		helper.assertValueEqual(empty.getCount(), 0, "items in the empty barrel");
		helper.assertTrue(connector.insertItem(0, new ItemStack(Items.STONE, 5), false).isEmpty() && empty.getCount() == 5, "stone must go in the empty barrel");
		helper.succeed();
	}

	@GameTest(template = "empty", timeoutTicks = 120)
	public static void hopperUpgradesWorkNextToConnectors(GameTestHelper helper)
	{
		ItemBarrelConnectorBlockEntity connector = placeConnector(helper);
		ItemBarrelBlockEntity below = placeBarrel(helper, POS.below(), Items.DIRT, 10);
		ItemBarrelBlockEntity above = placeBarrel(helper, POS.above(), Items.DIRT, 10);
		ItemBarrelBlockEntity side = placeBarrel(helper, POS.east(), Items.STONE, 10);
		install(helper, below, YabbaRegistry.UPGRADE_HOPPER.get());
		install(helper, above, YabbaRegistry.UPGRADE_HOPPER.get());
		connector.refresh();

		helper.onEachTick(() -> {
			helper.assertValueEqual(below.getCount() + above.getCount(), 20, "total dirt");
			helper.assertValueEqual(side.getCount(), 10, "stone");
		});
		helper.runAfterDelay(100, helper::succeed);
	}

	@GameTest(template = "empty")
	public static void connectorChangesSettingsOfItsBarrels(GameTestHelper helper)
	{
		ItemBarrelConnectorBlockEntity connector = placeConnector(helper);
		ItemBarrelBlockEntity linked = placeBarrel(helper, POS.east(), Items.DIRT, 5);
		ItemBarrelBlockEntity other = placeBarrel(helper, POS.west(2), Items.DIRT, 5);
		connector.refresh();
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.moveTo(Vec3.atCenterOf(connector.getBlockPos()).add(0, 0, 1.5));
		BarrelSettings locked = BarrelSettings.DEFAULT.withLocked(true);
		Optional<BlockPos> used = Optional.of(connector.getBlockPos());

		new SetBarrelSettingsPayload(other.getBlockPos(), used, locked).handle(player);
		helper.assertFalse(other.getSettings().locked(), "changed a barrel that isn't connected");
		new SetBarrelSettingsPayload(linked.getBlockPos(), Optional.of(other.getBlockPos()), locked).handle(player);
		helper.assertFalse(linked.getSettings().locked(), "used something else as a connector");
		new SetBarrelSettingsPayload(linked.getBlockPos(), used, locked).handle(player);
		helper.assertTrue(linked.getSettings().locked(), "connected barrel wasn't changed");

		player.moveTo(player.position().add(0, 0, 30));
		new SetBarrelSettingsPayload(linked.getBlockPos(), used, BarrelSettings.DEFAULT).handle(player);
		helper.assertTrue(linked.getSettings().locked(), "changed from far away");
		helper.succeed();
	}

	private static void assertCrafts(GameTestHelper helper, Item expected, Item... items)
	{
		CraftingInput input = CraftingInput.of(3, 3, Arrays.stream(items).map(ItemStack::new).toList());
		ItemStack result = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
				.map(recipe -> recipe.value().assemble(input, helper.getLevel().registryAccess()))
				.orElse(ItemStack.EMPTY);
		helper.assertTrue(result.is(expected), "wrong result: " + result);
	}

	@GameTest(template = "empty")
	public static void storageRecipesAndDrops(GameTestHelper helper)
	{
		Item n = Items.NETHER_BRICK, u = YabbaRegistry.UPGRADE_BLANK.get(), p = Items.OAK_PLANKS, c = Items.CHEST, d = Items.DIAMOND;
		assertCrafts(helper, YabbaRegistry.ANTIBARREL_ITEM.get(), n, Items.QUARTZ_BLOCK, n, n, Items.ENDER_CHEST, n, n, d, n);
		assertCrafts(helper, YabbaRegistry.ITEM_BARREL_CONNECTOR_ITEM.get(), p, u, p, c, d, c, p, u, p);
		placeConnector(helper);
		helper.assertTrue(breakBlock(helper).is(YabbaRegistry.ITEM_BARREL_CONNECTOR_ITEM.get()), "wrong drop");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void largeCountsAreShortened(GameTestHelper helper)
	{
		int[] counts = {7, 999, 1000, 1239, 12399, 999999, 1000000, 45678901, Integer.MAX_VALUE};
		String[] texts = {"7", "999", "1.00K", "1.23K", "12.3K", "999K", "1.00M", "45.6M", "2.14B"};

		for (int i = 0; i < counts.length; i++)
		{
			helper.assertValueEqual(BarrelMath.formatShort(counts[i]), texts[i], "text for " + counts[i]);
		}

		helper.succeed();
	}
}
