package com.latmod.yabba.client;

import com.latmod.yabba.Yabba;
import com.latmod.yabba.YabbaRegistry;
import com.latmod.yabba.block.BarrelShape;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * @author LatvianModder
 */
@Mod(value = Yabba.MOD_ID, dist = Dist.CLIENT)
public class YabbaClient
{
	public YabbaClient(IEventBus modBus)
	{
		modBus.addListener(YabbaClient::registerRenderers);
		modBus.addListener(YabbaClient::setup);
	}

	public static void openShapeScreen()
	{
		Minecraft.getInstance().setScreen(new SelectShapeScreen());
	}

	private static void setup(FMLClientSetupEvent event)
	{
		// Used by the item model to look like the selected shape. The values have to match its overrides.
		event.enqueueWork(() -> ItemProperties.register(YabbaRegistry.ITEM_BARREL_ITEM.get(), ResourceLocation.fromNamespaceAndPath(Yabba.MOD_ID, "shape"),
				(stack, level, entity, seed) -> BarrelShape.ofBarrelItem(stack).ordinal() / 8F));
	}

	private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event)
	{
		event.registerBlockEntityRenderer(YabbaRegistry.ITEM_BARREL_ENTITY.get(), ItemBarrelRenderer::new);
	}
}
