package com.latmod.yabba.net;

import com.latmod.yabba.Yabba;
import com.latmod.yabba.block.AntibarrelContents;
import com.latmod.yabba.menu.AntibarrelMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import java.util.List;

/**
 * Tells the client which stored items changed while the Antibarrel is open. A count of 0 removes the item.
 */
public record AntibarrelUpdatePayload(int containerId, List<AntibarrelContents.Entry> changes) implements CustomPacketPayload
{
	public static final Type<AntibarrelUpdatePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Yabba.MOD_ID, "antibarrel_update"));
	public static final StreamCodec<RegistryFriendlyByteBuf, AntibarrelUpdatePayload> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, AntibarrelUpdatePayload::containerId,
			AntibarrelContents.Entry.STREAM_CODEC.apply(ByteBufCodecs.list()), AntibarrelUpdatePayload::changes,
			AntibarrelUpdatePayload::new
	);

	@Override
	public Type<AntibarrelUpdatePayload> type()
	{
		return TYPE;
	}

	public void handle(Player player)
	{
		if (player.containerMenu instanceof AntibarrelMenu menu && menu.containerId == containerId)
		{
			changes.forEach(entry -> menu.getStorage().setCount(entry.item(), entry.count()));
		}
	}
}
