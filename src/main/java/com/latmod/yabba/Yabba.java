package com.latmod.yabba;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

/**
 * @author LatvianModder
 */
@Mod(Yabba.MOD_ID)
public class Yabba
{
	public static final String MOD_ID = "yabba";

	public Yabba(IEventBus modBus, ModContainer container)
	{
		YabbaRegistry.register(modBus);
		container.registerConfig(ModConfig.Type.SERVER, YabbaConfig.SPEC);
	}
}
