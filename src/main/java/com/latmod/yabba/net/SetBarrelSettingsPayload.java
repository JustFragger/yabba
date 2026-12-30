package com.latmod.yabba.net;

import com.latmod.yabba.Yabba;
import com.latmod.yabba.block.BarrelSettings;
import com.latmod.yabba.block.ItemBarrelBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Sent when the player closes the settings of a barrel after changing them.
 */
public record SetBarrelSettingsPayload(BlockPos pos, BarrelSettings settings) implements CustomPacketPayload
{
	public static final Type<SetBarrelSettingsPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Yabba.MOD_ID, "set_barrel_settings"));
	public static final StreamCodec<FriendlyByteBuf, SetBarrelSettingsPayload> STREAM_CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, SetBarrelSettingsPayload::pos,
			BarrelSettings.STREAM_CODEC, SetBarrelSettingsPayload::settings,
			SetBarrelSettingsPayload::new
	);

	private static final double EXTRA_REACH = 4D; // The same tolerance the game has for containers

	@Override
	public Type<SetBarrelSettingsPayload> type()
	{
		return TYPE;
	}

	public void handle(Player player)
	{
		Level level = player.level();

		// The distance comes first, it also makes sure that the chunk is loaded
		if (!player.isSpectator()
				&& player.canInteractWithBlock(pos, EXTRA_REACH)
				&& level.isLoaded(pos)
				&& level.mayInteract(player, pos)
				&& level.getBlockEntity(pos) instanceof ItemBarrelBlockEntity barrel)
		{
			barrel.setSettings(settings);
		}
	}
}
