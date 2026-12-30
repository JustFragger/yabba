package com.latmod.yabba;

import com.latmod.yabba.block.ItemBarrelBlock;
import com.latmod.yabba.block.ItemBarrelBlockEntity;
import com.latmod.yabba.core.Tier;
import com.latmod.yabba.item.CreativeUpgradeItem;
import com.latmod.yabba.item.TierUpgradeItem;
import com.latmod.yabba.item.UpgradeItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Function;

public final class YabbaRegistry
{
	private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, Yabba.MOD_ID);
	private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Yabba.MOD_ID);
	private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, Yabba.MOD_ID);
	private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Yabba.MOD_ID);

	public static final RegistryObject<ItemBarrelBlock> ITEM_BARREL = BLOCKS.register("item_barrel", () -> new ItemBarrelBlock(createProperties()));

	public static final RegistryObject<BlockItem> ITEM_BARREL_ITEM = registerItem("item_barrel", p -> new BlockItem(ITEM_BARREL.get(), p));

	public static final RegistryObject<Item> UPGRADE_BLANK = registerItem("upgrade_blank", Item::new);
	public static final RegistryObject<TierUpgradeItem> UPGRADE_IRON_TIER = registerItem("upgrade_iron_tier", p -> new TierUpgradeItem(Tier.IRON, p));
	public static final RegistryObject<TierUpgradeItem> UPGRADE_GOLD_TIER = registerItem("upgrade_gold_tier", p -> new TierUpgradeItem(Tier.GOLD, p));
	public static final RegistryObject<TierUpgradeItem> UPGRADE_DIAMOND_TIER = registerItem("upgrade_diamond_tier", p -> new TierUpgradeItem(Tier.DIAMOND, p));
	public static final RegistryObject<TierUpgradeItem> UPGRADE_STAR_TIER = registerItem("upgrade_star_tier", p -> new TierUpgradeItem(Tier.STAR, p));
	public static final RegistryObject<CreativeUpgradeItem> UPGRADE_CREATIVE = registerItem("upgrade_creative", CreativeUpgradeItem::new);
	public static final RegistryObject<UpgradeItem> UPGRADE_OBSIDIAN_SHELL = registerItem("upgrade_obsidian_shell", UpgradeItem::new);
	public static final RegistryObject<UpgradeItem> UPGRADE_VOID = registerItem("upgrade_void", UpgradeItem::new);
	public static final RegistryObject<UpgradeItem> UPGRADE_HOPPER = registerItem("upgrade_hopper", UpgradeItem::new);
	public static final RegistryObject<UpgradeItem> UPGRADE_REDSTONE_OUT = registerItem("upgrade_redstone_out", UpgradeItem::new);
	public static final RegistryObject<UpgradeItem> UPGRADE_PICKUP = registerItem("upgrade_pickup", UpgradeItem::new);
	public static final RegistryObject<UpgradeItem> UPGRADE_SMELTING = registerItem("upgrade_smelting", UpgradeItem::new);

	public static final RegistryObject<BlockEntityType<ItemBarrelBlockEntity>> ITEM_BARREL_ENTITY = BLOCK_ENTITIES.register("item_barrel",
			() -> BlockEntityType.Builder.of(ItemBarrelBlockEntity::new, ITEM_BARREL.get()).build(null));

	public static final RegistryObject<CreativeModeTab> TAB = TABS.register("yabba", () -> CreativeModeTab.builder()
			.title(Component.translatable("itemGroup.yabba"))
			.icon(() -> ITEM_BARREL_ITEM.get().getDefaultInstance())
			.displayItems((params, output) -> ITEMS.getEntries().forEach(item -> output.accept(item.get())))
			.build());

	private YabbaRegistry()
	{
	}

	private static <T extends Item> RegistryObject<T> registerItem(String id, Function<Item.Properties, T> factory)
	{
		return ITEMS.register(id, () -> factory.apply(new Item.Properties()));
	}

	private static BlockBehaviour.Properties createProperties()
	{
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.WOOD)
				.strength(2F, 8F)
				.sound(SoundType.WOOD)
				.noOcclusion()
				.isRedstoneConductor((state, level, pos) -> false); // Also lets chests open below barrels
	}

	static void register(IEventBus modBus)
	{
		BLOCKS.register(modBus);
		ITEMS.register(modBus);
		BLOCK_ENTITIES.register(modBus);
		TABS.register(modBus);
	}
}
