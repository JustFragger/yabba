package com.latmod.yabba;

import com.latmod.yabba.block.BarrelContents;
import com.latmod.yabba.block.ItemBarrelBlock;
import com.latmod.yabba.block.ItemBarrelBlockEntity;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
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

	public static final DeferredBlock<ItemBarrelBlock> ITEM_BARREL = BLOCKS.registerBlock("item_barrel", ItemBarrelBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.strength(2F, 8F)
			.sound(SoundType.WOOD)
			.noOcclusion());

	public static final DeferredItem<BlockItem> ITEM_BARREL_ITEM = ITEMS.registerSimpleBlockItem(ITEM_BARREL);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ItemBarrelBlockEntity>> ITEM_BARREL_ENTITY = BLOCK_ENTITIES.register("item_barrel",
			() -> BlockEntityType.Builder.of(ItemBarrelBlockEntity::new, ITEM_BARREL.get()).build(null));

	/**
	 * What a barrel holds while it is an item. Absent when the barrel is empty, so that empty barrels stack.
	 */
	public static final DeferredHolder<DataComponentType<?>, DataComponentType<BarrelContents>> BARREL_CONTENTS = COMPONENTS.registerComponentType("barrel_contents",
			builder -> builder.persistent(BarrelContents.CODEC).networkSynchronized(BarrelContents.STREAM_CODEC));

	public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("yabba", () -> CreativeModeTab.builder()
			.title(Component.translatable("itemGroup.yabba"))
			.icon(() -> ITEM_BARREL_ITEM.get().getDefaultInstance())
			.displayItems((params, output) -> output.accept(ITEM_BARREL_ITEM.get()))
			.build());

	private YabbaRegistry()
	{
	}

	static void register(IEventBus modBus)
	{
		BLOCKS.register(modBus);
		ITEMS.register(modBus);
		BLOCK_ENTITIES.register(modBus);
		COMPONENTS.register(modBus);
		TABS.register(modBus);
		modBus.addListener(YabbaRegistry::registerCapabilities);
	}

	private static void registerCapabilities(RegisterCapabilitiesEvent event)
	{
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ITEM_BARREL_ENTITY.get(), (barrel, side) -> barrel);
	}
}
