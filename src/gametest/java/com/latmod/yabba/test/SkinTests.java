package com.latmod.yabba.test;

import com.latmod.yabba.Yabba;
import com.latmod.yabba.YabbaRegistry;
import com.latmod.yabba.block.BarrelShape;
import com.latmod.yabba.block.BarrelSkin;
import com.latmod.yabba.block.ItemBarrelBlockEntity;
import com.latmod.yabba.block.SkinnedBlock;
import com.latmod.yabba.block.SkinnedBlockEntity;
import com.latmod.yabba.net.SelectSkinPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Arrays;
import java.util.List;

@GameTestHolder(Yabba.MOD_ID)
@PrefixGameTestTemplate(false)
public class SkinTests
{
	private static final BlockPos POS = new BlockPos(2, 2, 2);
	private static final ResourceLocation STONE = ResourceLocation.withDefaultNamespace("stone");
	private static final ResourceLocation MISSING = ResourceLocation.fromNamespaceAndPath("removed_mod", "marble");

	private static <T extends SkinnedBlockEntity> T place(GameTestHelper helper, Block block)
	{
		helper.setBlock(POS, Blocks.AIR);
		helper.setBlock(POS, block);
		return helper.getBlockEntity(POS);
	}

	private static ItemStack painter(ResourceLocation skin)
	{
		ItemStack stack = new ItemStack(YabbaRegistry.PAINTER.get());
		stack.set(YabbaRegistry.SKIN, skin);
		return stack;
	}

	private static void rightClick(GameTestHelper helper, Player player, ItemStack stack)
	{
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos pos = helper.absolutePos(POS);
		helper.getBlockState(POS).useItemOn(stack, helper.getLevel(), player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
	}

	private static ItemStack breakBlock(GameTestHelper helper)
	{
		helper.getLevel().destroyBlock(helper.absolutePos(POS), true);
		List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(POS)).inflate(2));
		helper.assertValueEqual(drops.size(), 1, "dropped stacks");
		ItemStack drop = drops.get(0).getItem().copy();
		drops.get(0).discard();
		return drop;
	}

	private static void placeItem(GameTestHelper helper, Player player, ItemStack stack)
	{
		helper.setBlock(POS.below(), Blocks.STONE);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos floor = helper.absolutePos(POS.below());
		((BlockItem) stack.getItem()).place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false)));
	}

	@GameTest(template = "empty")
	public static void painterKeepsContentsAndSurvivesBreaking(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemBarrelBlockEntity barrel = place(helper, YabbaRegistry.ITEM_BARREL.get());
		barrel.insertItem(0, new ItemStack(Items.COBBLESTONE, 50), false);
		rightClick(helper, player, new ItemStack(YabbaRegistry.UPGRADE_IRON_TIER.get()));
		rightClick(helper, player, painter(STONE));

		helper.assertValueEqual(barrel.getSkin(), STONE, "skin");
		helper.assertValueEqual(barrel.getCount(), 50, "count");
		helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "painters left");

		placeItem(helper, player, breakBlock(helper));
		ItemBarrelBlockEntity placed = helper.getBlockEntity(POS);
		helper.assertValueEqual(placed.getSkin(), STONE, "skin after placing");
		helper.assertValueEqual(placed.getCount(), 50, "count after placing");
		helper.assertValueEqual(placed.getUpgrades().size(), 1, "upgrades after placing");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void barrelsPaintedBackStackAgain(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		place(helper, YabbaRegistry.ITEM_BARREL.get());
		rightClick(helper, player, painter(STONE));
		rightClick(helper, player, painter(BarrelSkin.DEFAULT));
		helper.assertTrue(ItemStack.isSameItemSameComponents(breakBlock(helper), new ItemStack(YabbaRegistry.ITEM_BARREL_ITEM.get())), "barrel has extra data");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void skinsReachClientsAndSaves(GameTestHelper helper)
	{
		var registries = helper.getLevel().registryAccess();
		SkinnedBlockEntity entity = place(helper, YabbaRegistry.ITEM_BARREL.get());

		for (ResourceLocation skin : List.of(STONE, BarrelSkin.DEFAULT))
		{
			entity.setSkin(skin);

			for (CompoundTag tag : List.of(entity.getUpdateTag(registries), entity.saveWithFullMetadata(registries)))
			{
				ItemBarrelBlockEntity copy = new ItemBarrelBlockEntity(entity.getBlockPos(), entity.getBlockState());
				copy.setSkin(ResourceLocation.withDefaultNamespace("dirt"));
				copy.loadWithComponents(tag, registries);
				helper.assertValueEqual(copy.getSkin(), skin, "loaded skin");
			}
		}

		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void skinOfRemovedModKeepsItems(GameTestHelper helper)
	{
		var registries = helper.getLevel().registryAccess();
		ItemBarrelBlockEntity barrel = place(helper, YabbaRegistry.ITEM_BARREL.get());
		barrel.insertItem(0, new ItemStack(Items.DIAMOND, 50), false);
		barrel.setSkin(MISSING);
		helper.assertTrue(BarrelSkin.getBlock(MISSING) == Blocks.OAK_PLANKS, "missing skins must look like oak planks");

		ItemBarrelBlockEntity copy = new ItemBarrelBlockEntity(barrel.getBlockPos(), barrel.getBlockState());
		copy.loadWithComponents(barrel.saveWithFullMetadata(registries), registries);
		helper.assertValueEqual(copy.getCount(), 50, "count in loaded barrel");

		ItemStack drop = breakBlock(helper);
		ItemStack loaded = ItemStack.parseOptional(registries, (CompoundTag) drop.save(registries));
		helper.assertTrue(ItemStack.matches(drop, loaded) && loaded.has(YabbaRegistry.BARREL_CONTENTS), "barrel item lost its contents");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void onlyFullBlocksAreSkins(GameTestHelper helper)
	{
		for (Block block : List.of(Blocks.OAK_PLANKS, Blocks.STONE, Blocks.GLASS, Blocks.OAK_LOG, Blocks.CHERRY_PLANKS, Blocks.GRASS_BLOCK, Blocks.OAK_LEAVES, Blocks.SOUL_SAND, Blocks.FURNACE, Blocks.RED_CONCRETE))
		{
			helper.assertTrue(BarrelSkin.isSelectable(block), block + " must be selectable");
		}

		for (Block block : List.of(Blocks.AIR, Blocks.WATER, Blocks.TORCH, Blocks.OAK_SLAB, Blocks.CHEST, Blocks.SHULKER_BOX, Blocks.BARRIER, Blocks.INFESTED_STONE, YabbaRegistry.ITEM_BARREL.get(), YabbaRegistry.DECORATIVE_BLOCK.get(), YabbaRegistry.ANTIBARREL.get(), YabbaRegistry.ITEM_BARREL_CONNECTOR.get()))
		{
			helper.assertFalse(BarrelSkin.isSelectable(block), block + " must not be selectable");
		}

		helper.assertTrue(BarrelSkin.getSelectableSkins().size() > 300, "only " + BarrelSkin.getSelectableSkins().size() + " skins");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void serverRejectsInvalidSkins(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, painter(STONE));

		for (String id : List.of("removed_mod:marble", "minecraft:torch", "yabba:item_barrel"))
		{
			new SelectSkinPayload(ResourceLocation.parse(id)).handle(player);
			helper.assertValueEqual(BarrelSkin.ofItem(player.getMainHandItem()), STONE, "skin after selecting " + id);
		}

		new SelectSkinPayload(ResourceLocation.withDefaultNamespace("bricks")).handle(player);
		helper.assertValueEqual(BarrelSkin.ofItem(player.getMainHandItem()), ResourceLocation.withDefaultNamespace("bricks"), "selected skin");

		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
		new SelectSkinPayload(STONE).handle(player);
		helper.assertFalse(player.getMainHandItem().has(YabbaRegistry.SKIN), "stick was changed");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void decorativeBlockKeepsItsLook(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		place(helper, YabbaRegistry.DECORATIVE_BLOCK.get());
		helper.assertBlockProperty(POS, SkinnedBlock.SHAPE, BarrelShape.CRATE);
		helper.assertTrue(ItemStack.isSameItemSameComponents(breakBlock(helper), new ItemStack(YabbaRegistry.DECORATIVE_BLOCK_ITEM.get())), "unchanged block has extra data");

		ItemStack hammer = new ItemStack(YabbaRegistry.HAMMER.get());
		hammer.set(YabbaRegistry.SHAPE, BarrelShape.BARREL);
		place(helper, YabbaRegistry.DECORATIVE_BLOCK.get());
		rightClick(helper, player, hammer);
		rightClick(helper, player, painter(STONE));
		placeItem(helper, player, breakBlock(helper));

		SkinnedBlockEntity placed = helper.getBlockEntity(POS);
		helper.assertBlockProperty(POS, SkinnedBlock.SHAPE, BarrelShape.BARREL);
		helper.assertValueEqual(placed.getSkin(), STONE, "skin");
		helper.succeed();
	}

	private static void assertCrafts(GameTestHelper helper, ItemLike result, int count, Item... grid)
	{
		CraftingInput input = CraftingInput.of(3, 3, Arrays.stream(grid).map(ItemStack::new).toList());
		ItemStack out = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
				.map(r -> r.value().assemble(input, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
		helper.assertTrue(out.is(result.asItem()) && out.getCount() == count, "crafted " + out);
	}

	@GameTest(template = "empty")
	public static void painterAndDecorativeBlockCanBeCrafted(GameTestHelper helper)
	{
		Item b = YabbaRegistry.UPGRADE_BLANK.get(), w = Items.WHITE_WOOL, i = Items.IRON_INGOT, a = Items.AIR, p = Items.BIRCH_PLANKS;
		assertCrafts(helper, YabbaRegistry.PAINTER, 1, w, w, b, a, i, a, a, i, a);
		assertCrafts(helper, YabbaRegistry.DECORATIVE_BLOCK, 8, p, p, p, p, b, p, p, p, p);
		helper.succeed();
	}
}
