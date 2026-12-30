package com.latmod.yabba.client;

import com.latmod.yabba.YabbaRegistry;
import com.latmod.yabba.block.BarrelSkin;
import com.latmod.yabba.block.ItemBarrelBlock;
import com.latmod.yabba.block.SkinnedBlockEntity;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;

/**
 * @author LatvianModder
 */
public final class YabbaClient
{
	private YabbaClient()
	{
	}

	public static void init(IEventBus modBus, ModLoadingContext context)
	{
		context.registerConfig(ModConfig.Type.CLIENT, YabbaClientConfig.SPEC);
		modBus.addListener(YabbaClient::registerRenderers);
		modBus.addListener(YabbaClient::replaceModels);
		modBus.addListener(YabbaClient::registerBlockColors);
		modBus.addListener(YabbaClient::registerItemColors);
	}

	private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event)
	{
		event.registerBlockEntityRenderer(YabbaRegistry.ITEM_BARREL_ENTITY.get(), ItemBarrelRenderer::new);
	}

	private static void replaceModels(ModelEvent.ModifyBakingResult event)
	{
		SkinTextures.Cache textures = new SkinTextures.Cache();

		ItemBarrelBlock block = YabbaRegistry.ITEM_BARREL.get();

		for (BlockState state : block.getStateDefinition().getPossibleStates())
		{
			event.getModels().computeIfPresent(BlockModelShaper.stateToModelLocation(state), (id, model) -> new SkinnedModel(model, state, textures));
		}

		event.getModels().computeIfPresent(new ModelResourceLocation(YabbaRegistry.ITEM_BARREL.getId(), "inventory"), (id, model) -> new SkinnedItemModel.Selector(model));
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
		}, YabbaRegistry.ITEM_BARREL.get());
	}

	private static void registerItemColors(RegisterColorHandlersEvent.Item event)
	{
		event.register((stack, tintIndex) -> event.getItemColors().getColor(new ItemStack(BarrelSkin.getBlock(BarrelSkin.ofItem(stack))), tintIndex),
				YabbaRegistry.ITEM_BARREL.get());
	}
}
