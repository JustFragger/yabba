package com.latmod.yabba.client;

import com.latmod.yabba.Yabba;
import com.latmod.yabba.YabbaRegistry;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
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
	}

	private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event)
	{
		event.registerBlockEntityRenderer(YabbaRegistry.ITEM_BARREL_ENTITY.get(), ItemBarrelRenderer::new);
	}
}
