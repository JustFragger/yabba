package com.latmod.yabba.net;

import com.latmod.yabba.Yabba;
import com.latmod.yabba.menu.AntibarrelMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Sent when the player clicks on the stored items of an Antibarrel.
 *
 * @param item        only used to find the stored item. Empty to store the carried one.
 * @param toInventory moves the item to the inventory instead of the cursor
 */
public record AntibarrelClickPayload(int containerId, ItemStack item, boolean toInventory) implements CustomPacketPayload
{
	public static final Type<AntibarrelClickPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Yabba.MOD_ID, "antibarrel_click"));
	public static final StreamCodec<RegistryFriendlyByteBuf, AntibarrelClickPayload> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, AntibarrelClickPayload::containerId,
			ItemStack.OPTIONAL_STREAM_CODEC, AntibarrelClickPayload::item,
			ByteBufCodecs.BOOL, AntibarrelClickPayload::toInventory,
			AntibarrelClickPayload::new
	);

	@Override
	public Type<AntibarrelClickPayload> type()
	{
		return TYPE;
	}

	public void handle(Player player)
	{
		if (!player.isSpectator() && player.containerMenu instanceof AntibarrelMenu menu && menu.containerId == containerId && menu.stillValid(player))
		{
			menu.click(item, toInventory);
		}
	}
}
