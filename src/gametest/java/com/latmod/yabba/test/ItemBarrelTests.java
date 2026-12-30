package com.latmod.yabba.test;

import com.latmod.yabba.Yabba;
import com.latmod.yabba.YabbaRegistry;
import com.latmod.yabba.block.BarrelContents;
import com.latmod.yabba.block.ItemBarrelBlock;
import com.latmod.yabba.block.ItemBarrelBlockEntity;
import com.latmod.yabba.core.BarrelMath;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;

import java.util.List;

import static com.latmod.yabba.test.TestUtil.assertValueEqual;
import static com.latmod.yabba.test.TestUtil.craft;

@GameTestHolder(Yabba.MOD_ID)
@PrefixGameTestTemplate(false)
public class ItemBarrelTests
{
	private static final BlockPos POS = new BlockPos(2, 2, 2);

	private static ItemBarrelBlockEntity placeBarrel(GameTestHelper helper)
	{
		helper.setBlock(POS, YabbaRegistry.ITEM_BARREL.get()); // Faces north
		return (ItemBarrelBlockEntity) helper.getBlockEntity(POS);
	}

	private static void fill(ItemBarrelBlockEntity barrel, ItemStack stack, int count)
	{
		barrel.insertItem(0, stack.copyWithCount(count), false);
	}

	private static void assertContents(GameTestHelper helper, ItemBarrelBlockEntity barrel, ItemStack item, int count)
	{
		assertValueEqual(helper, barrel.getCount(), count, "barrel count");
		helper.assertTrue(ItemStack.isSameItemSameTags(barrel.getStoredItem(), item), "wrong item stored: " + barrel.getStoredItem());
	}

	@GameTest(template = "empty")
	public static void insertAndExtract(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper);
		IItemHandler handler = barrel.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.DOWN).orElse(null);
		ItemStack cobble = new ItemStack(Items.COBBLESTONE);
		helper.assertTrue(handler != null, "no item handler");

		helper.assertTrue(handler.insertItem(0, cobble.copyWithCount(64), true).isEmpty(), "simulated insert rejected");
		assertValueEqual(helper, barrel.getCount(), 0, "count after simulated insert");

		ItemStack input = cobble.copyWithCount(64);
		helper.assertTrue(handler.insertItem(0, input, false).isEmpty(), "insert rejected");
		assertValueEqual(helper, input.getCount(), 64, "input stack must not be modified");
		assertValueEqual(helper, handler.insertItem(0, new ItemStack(Items.DIRT, 10), false).getCount(), 10, "rejected dirt");
		assertValueEqual(helper, handler.insertItem(1, cobble.copyWithCount(10), false).getCount(), 10, "rejected by output slot");
		assertContents(helper, barrel, cobble, 64);

		assertValueEqual(helper, handler.insertItem(0, cobble.copyWithCount(5000), false).getCount(), 5000 - (4096 - 64), "overflow");
		assertContents(helper, barrel, cobble, 4096);
		assertValueEqual(helper, handler.getStackInSlot(1).getCount(), 4096, "visible count");
		handler.getStackInSlot(1).setCount(1);
		assertContents(helper, barrel, cobble, 4096);

		assertValueEqual(helper, handler.extractItem(1, 1000, true).getCount(), 64, "simulated extract");
		assertValueEqual(helper, barrel.getCount(), 4096, "count after simulated extract");
		helper.assertTrue(handler.extractItem(0, 64, false).isEmpty(), "input slot gave items");

		int total = 0;
		ItemStack out;
		while (!(out = handler.extractItem(1, 50, false)).isEmpty())
		{
			total += out.getCount();
		}

		assertValueEqual(helper, total, 4096, "total extracted");
		assertContents(helper, barrel, ItemStack.EMPTY, 0);
		helper.assertTrue(handler.insertItem(0, new ItemStack(Items.DIRT), false).isEmpty(), "emptied barrel must accept another item");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void itemComponentsMustMatch(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper);
		ItemStack damaged = new ItemStack(Items.DIAMOND_PICKAXE);
		damaged.setDamageValue(5);

		fill(barrel, damaged, 1);
		assertValueEqual(helper, barrel.insertItem(0, new ItemStack(Items.DIAMOND_PICKAXE), false).getCount(), 1, "undamaged pickaxe rejected");
		assertValueEqual(helper, barrel.getCapacity(damaged), 64, "capacity of unstackable items");
		assertValueEqual(helper, barrel.extractItem(1, 1, false).getDamageValue(), 5, "damage of extracted pickaxe");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void filledBarrelsCannotBeNested(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper);
		ItemStack filled = new ItemStack(YabbaRegistry.ITEM_BARREL_ITEM.get());
		new BarrelContents(new ItemStack(Items.DIRT), 5).applyToItem(filled);

		assertValueEqual(helper, barrel.insertItem(0, filled, false).getCount(), 1, "filled barrel rejected");
		helper.assertTrue(barrel.insertItem(0, new ItemStack(YabbaRegistry.ITEM_BARREL_ITEM.get()), false).isEmpty(), "empty barrel must be accepted");
		helper.succeed();
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void hoppersMoveItemsThrough(GameTestHelper helper)
	{
		helper.setBlock(POS.below(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		ItemBarrelBlockEntity barrel = placeBarrel(helper);
		helper.setBlock(POS.above(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		HopperBlockEntity top = (HopperBlockEntity) helper.getBlockEntity(POS.above());
		HopperBlockEntity bottom = (HopperBlockEntity) helper.getBlockEntity(POS.below());
		top.setItem(0, new ItemStack(Items.COBBLESTONE, 10));

		helper.onEachTick(() -> assertValueEqual(helper, top.countItem(Items.COBBLESTONE) + barrel.getCount() + bottom.countItem(Items.COBBLESTONE), 10, "total items"));
		helper.succeedWhen(() -> assertValueEqual(helper, bottom.countItem(Items.COBBLESTONE), 10, "items in bottom hopper"));
	}

	@GameTest(template = "empty")
	public static void savesAndLoads(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper);
		ItemStack named = new ItemStack(Items.COBBLESTONE);
		named.setHoverName(Component.literal("Rock"));
		fill(barrel, named, 3000);

		CompoundTag tag = barrel.saveWithFullMetadata();
		BlockEntity loaded = BlockEntity.loadStatic(barrel.getBlockPos(), barrel.getBlockState(), tag);

		helper.assertTrue(loaded instanceof ItemBarrelBlockEntity, "barrel did not load");
		assertContents(helper, (ItemBarrelBlockEntity) loaded, named, 3000);
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void keepsContentsWhenBrokenAndPlaced(GameTestHelper helper)
	{
		ItemStack cobble = new ItemStack(Items.COBBLESTONE);
		fill(placeBarrel(helper), cobble, 3000);
		helper.getLevel().destroyBlock(helper.absolutePos(POS), true);

		List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(POS)).inflate(2));
		assertValueEqual(helper, drops.size(), 1, "dropped stacks");
		ItemStack drop = drops.get(0).getItem().copy();
		drops.get(0).discard();
		helper.assertTrue(new BarrelContents(cobble, 3000).equals(BarrelContents.of(drop)), "contents of dropped barrel");

		helper.setBlock(POS.below(), Blocks.STONE);
		Player player = helper.makeMockSurvivalPlayer();
		player.setItemInHand(InteractionHand.MAIN_HAND, drop);
		BlockPos floor = helper.absolutePos(POS.below());
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false);
		YabbaRegistry.ITEM_BARREL_ITEM.get().place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, drop, hit));

		assertContents(helper, (ItemBarrelBlockEntity) helper.getBlockEntity(POS), cobble, 3000);
		helper.assertTrue(player.getMainHandItem().isEmpty(), "placed barrel must be used up");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void emptyBarrelsDropStackable(GameTestHelper helper)
	{
		placeBarrel(helper);
		helper.getLevel().destroyBlock(helper.absolutePos(POS), true);
		List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(POS)).inflate(2));
		assertValueEqual(helper, drops.size(), 1, "dropped stacks");
		helper.assertTrue(ItemStack.isSameItemSameTags(drops.get(0).getItem(), new ItemStack(YabbaRegistry.ITEM_BARREL_ITEM.get())), "empty barrel has extra data");
		drops.get(0).discard();
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void renamedBarrelsKeepTheirName(GameTestHelper helper)
	{
		helper.setBlock(POS.below(), Blocks.STONE);
		Player player = helper.makeMockSurvivalPlayer();
		ItemStack stack = new ItemStack(YabbaRegistry.ITEM_BARREL_ITEM.get());
		stack.setHoverName(Component.literal("Rocks"));
		BlockPos floor = helper.absolutePos(POS.below());
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false);
		YabbaRegistry.ITEM_BARREL_ITEM.get().place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack.copy(), hit));
		helper.getLevel().destroyBlock(helper.absolutePos(POS), true);

		List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(POS)).inflate(2));
		assertValueEqual(helper, drops.size(), 1, "dropped stacks");
		helper.assertTrue(ItemStack.isSameItemSameTags(drops.get(0).getItem(), stack), "dropped " + drops.get(0).getItem().getTag());
		drops.get(0).discard();
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void clientsSeeContentsAndEmptying(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper);
		ItemBarrelBlockEntity client = new ItemBarrelBlockEntity(barrel.getBlockPos(), barrel.getBlockState());
		ItemStack cobble = new ItemStack(Items.COBBLESTONE);

		fill(barrel, cobble, 40);
		client.load(barrel.getUpdateTag());
		assertContents(helper, client, cobble, 40);

		barrel.extractItem(1, 64, false);
		helper.assertFalse(barrel.getUpdateTag().isEmpty(), "clients ignore empty update tags");
		client.load(barrel.getUpdateTag());
		assertContents(helper, client, ItemStack.EMPTY, 0);
		helper.assertTrue(barrel.getUpdatePacket() != null, "no update packet");
		helper.succeed();
	}

	private static void rightClick(GameTestHelper helper, Player player)
	{
		BlockPos pos = helper.absolutePos(POS);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
		helper.getBlockState(POS).use(helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
	}

	private static void leftClick(GameTestHelper helper, Player player, Direction side)
	{
		Vec3 center = Vec3.atCenterOf(helper.absolutePos(POS));
		player.setPos(center.add(side.getStepX() * 2, -player.getEyeHeight(), side.getStepZ() * 2));
		player.lookAt(EntityAnchorArgument.Anchor.EYES, center);
		helper.getBlockState(POS).attack(helper.getLevel(), helper.absolutePos(POS), player);
	}

	@GameTest(template = "empty")
	public static void clicksMoveItems(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper);
		ItemStack cobble = new ItemStack(Items.COBBLESTONE);
		Player player = helper.makeMockSurvivalPlayer();
		player.getInventory().selected = 0;
		player.getInventory().setItem(0, cobble.copyWithCount(64));
		player.getInventory().setItem(10, cobble.copyWithCount(30));
		player.getInventory().setItem(11, new ItemStack(Items.DIRT, 7));

		rightClick(helper, player);
		assertContents(helper, barrel, cobble, 64);
		helper.assertTrue(player.getMainHandItem().isEmpty(), "held stack must be used up");

		rightClick(helper, player);
		assertContents(helper, barrel, cobble, 94);
		assertValueEqual(helper, player.getInventory().countItem(Items.DIRT), 7, "dirt left in inventory");

		helper.runAfterDelay(5, () -> {
			leftClick(helper, player, Direction.EAST);
			assertValueEqual(helper, barrel.getCount(), 94, "count after clicking the side");
			leftClick(helper, player, Direction.NORTH);
			assertValueEqual(helper, barrel.getCount(), 93, "count after clicking the front");
			assertValueEqual(helper, player.getInventory().countItem(Items.COBBLESTONE), 1, "cobblestone given");
		});

		helper.runAfterDelay(10, () -> {
			player.setShiftKeyDown(true);
			leftClick(helper, player, Direction.NORTH);
			assertValueEqual(helper, barrel.getCount(), 29, "count after sneak-clicking the front");
			assertValueEqual(helper, player.getInventory().countItem(Items.COBBLESTONE), 65, "cobblestone after a stack");
			helper.succeed();
		});
	}

	@GameTest(template = "empty")
	public static void facesThePlayerAndRotates(GameTestHelper helper)
	{
		helper.setBlock(POS.below(), Blocks.STONE);
		Player player = helper.makeMockSurvivalPlayer();
		player.setYRot(Direction.EAST.toYRot());
		ItemStack stack = new ItemStack(YabbaRegistry.ITEM_BARREL_ITEM.get());
		BlockPos floor = helper.absolutePos(POS.below());
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false);
		YabbaRegistry.ITEM_BARREL_ITEM.get().place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, hit));
		helper.assertBlockProperty(POS, ItemBarrelBlock.FACING, Direction.WEST);
		assertValueEqual(helper, helper.getBlockState(POS).rotate(Rotation.CLOCKWISE_90).getValue(ItemBarrelBlock.FACING), Direction.NORTH, "rotated facing");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void canBeCrafted(GameTestHelper helper)
	{
		ItemStack log = new ItemStack(Items.SPRUCE_LOG);
		List<ItemStack> input = List.of(log, new ItemStack(Items.OAK_SLAB), log, log, ItemStack.EMPTY, log, log, log, log);
		ItemStack result = craft(helper, 3, input);
		helper.assertTrue(result.is(YabbaRegistry.ITEM_BARREL_ITEM.get()), "crafted " + result);
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void barrelMathDoesNotOverflow(GameTestHelper helper)
	{
		assertValueEqual(helper, BarrelMath.capacity(1000000000, 99), BarrelMath.MAX_ITEMS, "huge capacity");
		assertValueEqual(helper, BarrelMath.insertAmount(BarrelMath.MAX_ITEMS - 1, BarrelMath.MAX_ITEMS, Integer.MAX_VALUE), 1, "almost full");
		assertValueEqual(helper, BarrelMath.insertAmount(500, 100, 10), 0, "above lowered capacity");
		assertValueEqual(helper, BarrelMath.formatCount(64, 64), "64", "one stack");
		assertValueEqual(helper, BarrelMath.formatCount(202, 64), "3x64+10", "stacks and rest");
		assertValueEqual(helper, BarrelMath.formatCount(128, 64), "2x64", "whole stacks");
		assertValueEqual(helper, BarrelMath.formatCount(5, 1), "5", "unstackable items");
		helper.succeed();
	}
}
