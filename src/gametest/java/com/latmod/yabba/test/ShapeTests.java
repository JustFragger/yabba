package com.latmod.yabba.test;

import com.latmod.yabba.Yabba;
import com.latmod.yabba.YabbaRegistry;
import com.latmod.yabba.block.BarrelShape;
import com.latmod.yabba.block.ItemBarrelBlock;
import com.latmod.yabba.block.ItemBarrelBlockEntity;
import com.latmod.yabba.item.HammerItem;
import com.latmod.yabba.net.SelectShapePayload;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(Yabba.MOD_ID)
@PrefixGameTestTemplate(false)
public class ShapeTests
{
	private static final BlockPos POS = new BlockPos(2, 2, 2);

	private static ItemBarrelBlockEntity placeBarrel(GameTestHelper helper)
	{
		helper.setBlock(POS, YabbaRegistry.ITEM_BARREL.get());
		return helper.getBlockEntity(POS);
	}

	private static void rightClick(GameTestHelper helper, Player player, ItemStack stack)
	{
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos pos = helper.absolutePos(POS);
		helper.getBlockState(POS).useItemOn(stack, helper.getLevel(), player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
	}

	private static ItemStack hammer(BarrelShape shape)
	{
		ItemStack stack = new ItemStack(YabbaRegistry.HAMMER.get());
		stack.set(YabbaRegistry.SHAPE, shape);
		return stack;
	}

	private static ItemStack breakBarrel(GameTestHelper helper)
	{
		helper.getLevel().destroyBlock(helper.absolutePos(POS), true);
		List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(POS)).inflate(2));
		helper.assertValueEqual(drops.size(), 1, "dropped stacks");
		ItemStack drop = drops.get(0).getItem().copy();
		drops.get(0).discard();
		return drop;
	}

	@GameTest(template = "empty")
	public static void hammerKeepsContents(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		barrel.insertItem(0, new ItemStack(Items.COBBLESTONE, 64), false);
		rightClick(helper, player, new ItemStack(YabbaRegistry.UPGRADE_IRON_TIER.get()));

		for (BarrelShape shape : BarrelShape.values())
		{
			ItemStack hammer = hammer(shape);
			rightClick(helper, player, hammer);
			helper.assertBlockProperty(POS, ItemBarrelBlock.SHAPE, shape);
			helper.assertValueEqual(hammer.getCount(), 1, "hammers left");
			helper.assertTrue(helper.getBlockEntity(POS) == barrel, "barrel was replaced");
			helper.assertValueEqual(barrel.getCount(), 64, "count");
			helper.assertValueEqual(barrel.getUpgrades().size(), 1, "upgrades");
		}

		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void shapeSurvivesBreakingAndPlacing(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.setBlock(POS.below(), Blocks.STONE);

		for (BarrelShape shape : BarrelShape.values())
		{
			placeBarrel(helper).insertItem(0, new ItemStack(Items.COBBLESTONE, 10), false);
			rightClick(helper, player, hammer(shape));
			ItemStack drop = breakBarrel(helper);
			helper.assertValueEqual(BarrelShape.ofBarrelItem(drop), shape, "shape of dropped barrel");

			player.setItemInHand(InteractionHand.MAIN_HAND, drop);
			BlockPos floor = helper.absolutePos(POS.below());
			YabbaRegistry.ITEM_BARREL_ITEM.get().place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, drop, new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false)));
			helper.assertBlockProperty(POS, ItemBarrelBlock.SHAPE, shape);
			ItemBarrelBlockEntity placed = helper.getBlockEntity(POS);
			helper.assertValueEqual(placed.getCount(), 10, "count of placed barrel");
			helper.setBlock(POS, Blocks.AIR); // Otherwise the next round would reuse this barrel and its contents
		}

		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void barrelsChangedBackStackAgain(GameTestHelper helper)
	{
		placeBarrel(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		rightClick(helper, player, hammer(BarrelShape.SLAB));
		rightClick(helper, player, hammer(BarrelShape.BARREL));
		helper.assertTrue(ItemStack.isSameItemSameComponents(breakBarrel(helper), new ItemStack(YabbaRegistry.ITEM_BARREL_ITEM.get())), "barrel has extra data");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void thinShapesSitAtTheBack(GameTestHelper helper)
	{
		for (Direction facing : Direction.Plane.HORIZONTAL)
		{
			BlockState state = YabbaRegistry.ITEM_BARREL.get().defaultBlockState().setValue(ItemBarrelBlock.FACING, facing).setValue(ItemBarrelBlock.SHAPE, BarrelShape.COVER);
			helper.setBlock(POS, state);
			AABB box = helper.getBlockState(POS).getShape(helper.getLevel(), helper.absolutePos(POS)).bounds();
			Vec3 offset = box.getCenter().subtract(0.5, 0.5, 0.5);
			helper.assertTrue(offset.distanceTo(Vec3.atLowerCornerOf(facing.getOpposite().getNormal()).scale(0.4375)) < 0.001, facing + " cover is at " + offset);
			helper.assertTrue(Math.abs(box.getXsize() * box.getYsize() * box.getZsize() - 0.125) < 0.001, "wrong thickness");
		}

		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void frontOfCoverGivesItems(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		barrel.insertItem(0, new ItemStack(Items.COBBLESTONE, 10), false);
		rightClick(helper, player, hammer(BarrelShape.COVER));
		player.getInventory().clearContent();

		Vec3 center = Vec3.atCenterOf(helper.absolutePos(POS));
		player.setPos(center.add(0, -player.getEyeHeight(), -2));
		player.lookAt(EntityAnchorArgument.Anchor.EYES, center);
		helper.getBlockState(POS).attack(helper.getLevel(), helper.absolutePos(POS), player);
		helper.assertValueEqual(barrel.getCount(), 9, "count");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void selectionOnlyChangesHeldHammer(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(YabbaRegistry.HAMMER.get()));
		new SelectShapePayload(BarrelShape.CRATE).handle(player);
		helper.assertValueEqual(HammerItem.getShape(player.getMainHandItem()), BarrelShape.CRATE, "selected shape");

		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
		new SelectShapePayload(BarrelShape.CRATE).handle(player);
		helper.assertTrue(ItemStack.isSameItemSameComponents(player.getMainHandItem(), new ItemStack(Items.STICK)), "stick was changed");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void hammerCanBeCrafted(GameTestHelper helper)
	{
		ItemStack wool = new ItemStack(Items.RED_WOOL), iron = new ItemStack(Items.IRON_INGOT), blank = new ItemStack(YabbaRegistry.UPGRADE_BLANK.get()), air = ItemStack.EMPTY;
		CraftingInput input = CraftingInput.of(3, 3, List.of(wool, blank, wool, air, iron, air, air, iron, air));
		ItemStack result = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
				.map(r -> r.value().assemble(input, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
		helper.assertTrue(result.is(YabbaRegistry.HAMMER.get()), "crafted " + result);
		helper.succeed();
	}
}
