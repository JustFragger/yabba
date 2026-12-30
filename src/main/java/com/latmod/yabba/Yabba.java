package com.latmod.yabba;

import com.latmod.yabba.client.YabbaClient;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * @author LatvianModder
 */
@Mod(Yabba.MOD_ID)
public class Yabba
{
	public static final String MOD_ID = "yabba";

	// Forge 47.1 to 47.3 can't pass the context to the constructor yet
	@SuppressWarnings("removal")
	public Yabba()
	{
		IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
		ModLoadingContext context = ModLoadingContext.get();
		YabbaRegistry.register(modBus);
		MinecraftForge.EVENT_BUS.addListener(PickupHandler::onItemPickup);
		context.registerConfig(ModConfig.Type.SERVER, YabbaConfig.SPEC);

		if (FMLEnvironment.dist == Dist.CLIENT)
		{
			YabbaClient.init(modBus, context);
		}
	}
}
