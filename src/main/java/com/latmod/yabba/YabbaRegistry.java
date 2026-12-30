package com.latmod.yabba;

import com.latmod.yabba.block.BarrelContents;
import com.latmod.yabba.block.BarrelSettings;
import com.latmod.yabba.block.BarrelShape;
import com.latmod.yabba.block.BarrelUpgrades;
import com.latmod.yabba.block.DecorativeBlock;
import com.latmod.yabba.block.DecorativeBlockEntity;
import com.latmod.yabba.block.ItemBarrelBlock;
import com.latmod.yabba.block.ItemBarrelBlockEntity;
import com.latmod.yabba.client.YabbaClient;
import com.latmod.yabba.core.Tier;
import com.latmod.yabba.item.CreativeUpgradeItem;
import com.latmod.yabba.item.HammerItem;
import com.latmod.yabba.item.PainterItem;
import com.latmod.yabba.item.TierUpgradeItem;
import com.latmod.yabba.item.UpgradeItem;
import com.latmod.yabba.item.WrenchItem;
import com.latmod.yabba.net.OpenBarrelSettingsPayload;
import com.latmod.yabba.net.SelectShapePayload;
import com.latmod.yabba.net.SelectSkinPayload;
import com.latmod.yabba.net.SetBarrelSettingsPayload;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class YabbaRegistry
{
	private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Yabba.MOD_ID);
	private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Yabba.MOD_ID);
	private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Yabba.MOD_ID);
	private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Yabba.MOD_ID);
	private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Yabba.MOD_ID);

	public static final DeferredBlock<ItemBarrelBlock> ITEM_BARREL = BLOCKS.registerBlock("item_barrel", ItemBarrelBlock::new, createProperties());
	public static final DeferredBlock<DecorativeBlock> DECORATIVE_BLOCK = BLOCKS.registerBlock("decorative_block", DecorativeBlock::new, createProperties());

	public static final DeferredItem<BlockItem> ITEM_BARREL_ITEM = ITEMS.registerSimpleBlockItem(ITEM_BARREL);
	public static final DeferredItem<BlockItem> DECORATIVE_BLOCK_ITEM = ITEMS.registerSimpleBlockItem(DECORATIVE_BLOCK);

	public static final DeferredItem<HammerItem> HAMMER = ITEMS.registerItem("hammer", HammerItem::new);
	public static final DeferredItem<PainterItem> PAINTER = ITEMS.registerItem("painter", PainterItem::new);
	public static final DeferredItem<WrenchItem> WRENCH = ITEMS.registerItem("wrench", WrenchItem::new);

	public static final DeferredItem<Item> UPGRADE_BLANK = ITEMS.registerSimpleItem("upgrade_blank");
	public static final DeferredItem<TierUpgradeItem> UPGRADE_IRON_TIER = ITEMS.registerItem("upgrade_iron_tier", p -> new TierUpgradeItem(Tier.IRON, p));
	public static final DeferredItem<TierUpgradeItem> UPGRADE_GOLD_TIER = ITEMS.registerItem("upgrade_gold_tier", p -> new TierUpgradeItem(Tier.GOLD, p));
	public static final DeferredItem<TierUpgradeItem> UPGRADE_DIAMOND_TIER = ITEMS.registerItem("upgrade_diamond_tier", p -> new TierUpgradeItem(Tier.DIAMOND, p));
	public static final DeferredItem<TierUpgradeItem> UPGRADE_STAR_TIER = ITEMS.registerItem("upgrade_star_tier", p -> new TierUpgradeItem(Tier.STAR, p));
	public static final DeferredItem<CreativeUpgradeItem> UPGRADE_CREATIVE = ITEMS.registerItem("upgrade_creative", CreativeUpgradeItem::new);
	public static final DeferredItem<UpgradeItem> UPGRADE_OBSIDIAN_SHELL = ITEMS.registerItem("upgrade_obsidian_shell", UpgradeItem::new);
	public static final DeferredItem<UpgradeItem> UPGRADE_VOID = ITEMS.registerItem("upgrade_void", UpgradeItem::new);
	public static final DeferredItem<UpgradeItem> UPGRADE_HOPPER = ITEMS.registerItem("upgrade_hopper", UpgradeItem::new);
	public static final DeferredItem<UpgradeItem> UPGRADE_REDSTONE_OUT = ITEMS.registerItem("upgrade_redstone_out", UpgradeItem::new);
	public static final DeferredItem<UpgradeItem> UPGRADE_PICKUP = ITEMS.registerItem("upgrade_pickup", UpgradeItem::new);
	public static final DeferredItem<UpgradeItem> UPGRADE_SMELTING = ITEMS.registerItem("upgrade_smelting", UpgradeItem::new);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ItemBarrelBlockEntity>> ITEM_BARREL_ENTITY = BLOCK_ENTITIES.register("item_barrel",
			() -> BlockEntityType.Builder.of(ItemBarrelBlockEntity::new, ITEM_BARREL.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DecorativeBlockEntity>> DECORATIVE_BLOCK_ENTITY = BLOCK_ENTITIES.register("decorative_block",
			() -> BlockEntityType.Builder.of(DecorativeBlockEntity::new, DECORATIVE_BLOCK.get()).build(null));

	/**
	 * What a barrel holds while it is an item. Absent when the barrel is empty, so that empty barrels stack.
	 */
	public static final DeferredHolder<DataComponentType<?>, DataComponentType<BarrelContents>> BARREL_CONTENTS = COMPONENTS.registerComponentType("barrel_contents",
			builder -> builder.persistent(BarrelContents.CODEC).networkSynchronized(BarrelContents.STREAM_CODEC));

	/**
	 * The upgrades of a barrel while it is an item. Absent when it has none.
	 */
	public static final DeferredHolder<DataComponentType<?>, DataComponentType<BarrelUpgrades>> BARREL_UPGRADES = COMPONENTS.registerComponentType("barrel_upgrades",
			builder -> builder.persistent(BarrelUpgrades.CODEC).networkSynchronized(BarrelUpgrades.STREAM_CODEC));

	/**
	 * The settings of a barrel while it is an item. Absent when nothing was changed.
	 */
	public static final DeferredHolder<DataComponentType<?>, DataComponentType<BarrelSettings>> BARREL_SETTINGS = COMPONENTS.registerComponentType("barrel_settings",
			builder -> builder.persistent(BarrelSettings.CODEC).networkSynchronized(BarrelSettings.STREAM_CODEC));

	/**
	 * The shape selected on a hammer.
	 */
	public static final DeferredHolder<DataComponentType<?>, DataComponentType<BarrelShape>> SHAPE = COMPONENTS.registerComponentType("shape",
			builder -> builder.persistent(BarrelShape.CODEC).networkSynchronized(BarrelShape.STREAM_CODEC));

	/**
	 * The skin of a barrel or decorative block, or the one selected on a painter. Absent for oak planks.
	 */
	public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResourceLocation>> SKIN = COMPONENTS.registerComponentType("skin",
			builder -> builder.persistent(ResourceLocation.CODEC).networkSynchronized(ResourceLocation.STREAM_CODEC));

	public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("yabba", () -> CreativeModeTab.builder()
			.title(Component.translatable("itemGroup.yabba"))
			.icon(() -> ITEM_BARREL_ITEM.get().getDefaultInstance())
			.displayItems((params, output) -> ITEMS.getEntries().forEach(item -> output.accept(item.get())))
			.build());

	private YabbaRegistry()
	{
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
		COMPONENTS.register(modBus);
		TABS.register(modBus);
		modBus.addListener(YabbaRegistry::registerCapabilities);
		modBus.addListener(YabbaRegistry::registerPayloads);
	}

	private static void registerPayloads(RegisterPayloadHandlersEvent event)
	{
		event.registrar("1")
				.playToServer(SelectShapePayload.TYPE, SelectShapePayload.STREAM_CODEC, (payload, context) -> payload.handle(context.player()))
				.playToServer(SelectSkinPayload.TYPE, SelectSkinPayload.STREAM_CODEC, (payload, context) -> payload.handle(context.player()))
				.playToServer(SetBarrelSettingsPayload.TYPE, SetBarrelSettingsPayload.STREAM_CODEC, (payload, context) -> payload.handle(context.player()))
				.playToClient(OpenBarrelSettingsPayload.TYPE, OpenBarrelSettingsPayload.STREAM_CODEC, (payload, context) -> YabbaClient.openSettingsScreen(payload.pos()));
	}

	private static void registerCapabilities(RegisterCapabilitiesEvent event)
	{
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ITEM_BARREL_ENTITY.get(), (barrel, side) -> barrel);
	}
}
