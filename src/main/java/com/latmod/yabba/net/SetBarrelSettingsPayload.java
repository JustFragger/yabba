package com.latmod.yabba.net;

import com.latmod.yabba.Yabba;
import com.latmod.yabba.block.BarrelSettings;
import com.latmod.yabba.block.ItemBarrelBlockEntity;
import com.latmod.yabba.block.ItemBarrelConnectorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.Optional;

/**
 * Sent when the player closes the settings of a barrel after changing them.
 *
 * @param connector allows changing barrels that are out of reach, but connected to this connector
 */
public record SetBarrelSettingsPayload(BlockPos pos, Optional<BlockPos> connector, BarrelSettings settings) implements CustomPacketPayload
{
	public static final Type<SetBarrelSettingsPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Yabba.MOD_ID, "set_barrel_settings"));
	public static final StreamCodec<FriendlyByteBuf, SetBarrelSettingsPayload> STREAM_CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, SetBarrelSettingsPayload::pos,
			BlockPos.STREAM_CODEC.apply(ByteBufCodecs::optional), SetBarrelSettingsPayload::connector,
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
		BlockPos used = connector.orElse(pos);

		if (player.isSpectator() || !player.canInteractWithBlock(used, EXTRA_REACH) || !canUse(player, level, used) || !canUse(player, level, pos))
		{
			return;
		}

		if (level.getBlockEntity(pos) instanceof ItemBarrelBlockEntity barrel
				&& (connector.isEmpty() || level.getBlockEntity(used) instanceof ItemBarrelConnectorBlockEntity entity && entity.getBarrels().contains(barrel)))
		{
			barrel.setSettings(settings);
		}
	}

	private static boolean canUse(Player player, Level level, BlockPos pos)
	{
		return level.isLoaded(pos) && level.mayInteract(player, pos);
	}
}
