package com.latmod.yabba.client;

import com.latmod.yabba.Yabba;
import com.latmod.yabba.YabbaRegistry;
import com.latmod.yabba.block.BarrelSkin;
import com.latmod.yabba.block.ItemBarrelBlockEntity;
import com.latmod.yabba.block.SkinnedBlock;
import com.latmod.yabba.block.SkinnedBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * @author LatvianModder
 */
@Mod(value = Yabba.MOD_ID, dist = Dist.CLIENT)
public class YabbaClient
{
	public YabbaClient(IEventBus modBus, ModContainer container)
	{
		container.registerConfig(ModConfig.Type.CLIENT, YabbaClientConfig.SPEC);
		modBus.addListener(YabbaClient::registerRenderers);
		modBus.addListener(YabbaClient::registerScreens);
		modBus.addListener(YabbaClient::replaceModels);
		modBus.addListener(YabbaClient::registerBlockColors);
		modBus.addListener(YabbaClient::registerItemColors);
	}

	public static void openShapeScreen()
	{
		Minecraft.getInstance().setScreen(new SelectShapeScreen());
	}

	public static void openSkinScreen()
	{
		Minecraft.getInstance().setScreen(new SelectSkinScreen());
	}

	public static void openSettingsScreen(BlockPos pos)
	{
		Minecraft minecraft = Minecraft.getInstance();

		if (minecraft.level != null && minecraft.level.getBlockEntity(pos) instanceof ItemBarrelBlockEntity barrel)
		{
			minecraft.setScreen(new BarrelSettingsScreen(barrel));
		}
	}

	public static void openConnectorScreen(BlockPos pos, List<BlockPos> positions)
	{
		Minecraft minecraft = Minecraft.getInstance();
		List<ItemBarrelBlockEntity> barrels = new ArrayList<>();

		for (BlockPos barrelPos : positions)
		{
			// Barrels that are too far away aren't known to the client
			if (minecraft.level != null && minecraft.level.getBlockEntity(barrelPos) instanceof ItemBarrelBlockEntity barrel)
			{
				barrels.add(barrel);
			}
		}

		minecraft.setScreen(new ConnectorScreen(pos, barrels));
	}

	private static void registerScreens(RegisterMenuScreensEvent event)
	{
		event.register(YabbaRegistry.ANTIBARREL_MENU.get(), AntibarrelScreen::new);
	}

	private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event)
	{
		event.registerBlockEntityRenderer(YabbaRegistry.ITEM_BARREL_ENTITY.get(), ItemBarrelRenderer::new);
	}

	private static void replaceModels(ModelEvent.ModifyBakingResult event)
	{
		SkinTextures.Cache textures = new SkinTextures.Cache();

		for (SkinnedBlock block : List.of(YabbaRegistry.ITEM_BARREL.get(), YabbaRegistry.DECORATIVE_BLOCK.get()))
		{
			for (BlockState state : block.getStateDefinition().getPossibleStates())
			{
				event.getModels().computeIfPresent(BlockModelShaper.stateToModelLocation(state), (id, model) -> new SkinnedModel(model, state, textures));
			}

			event.getModels().computeIfPresent(ModelResourceLocation.inventory(block.builtInRegistryHolder().key().location()), (id, model) -> new SkinnedItemModel.Selector(model));
		}
	}

	// Skins like grass and leaves keep their color

	private static void registerBlockColors(RegisterColorHandlersEvent.Block event)
	{
		event.register((state, level, pos, tintIndex) -> {
			if (level != null && pos != null && level.getBlockEntity(pos) instanceof SkinnedBlockEntity entity)
			{
				return event.getBlockColors().getColor(BarrelSkin.getBlock(entity.getSkin()).defaultBlockState(), level, pos, tintIndex);
			}

			return -1;
		}, YabbaRegistry.ITEM_BARREL.get(), YabbaRegistry.DECORATIVE_BLOCK.get());
	}

	private static void registerItemColors(RegisterColorHandlersEvent.Item event)
	{
		event.register((stack, tintIndex) -> event.getItemColors().getColor(new ItemStack(BarrelSkin.getBlock(BarrelSkin.ofItem(stack))), tintIndex),
				YabbaRegistry.ITEM_BARREL.get(), YabbaRegistry.DECORATIVE_BLOCK.get());
	}
}
