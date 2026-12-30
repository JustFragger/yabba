package com.latmod.yabba.net;

import com.latmod.yabba.Yabba;
import com.latmod.yabba.YabbaRegistry;
import com.latmod.yabba.block.BarrelSkin;
import com.latmod.yabba.item.PainterItem;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Sent when the player selects a skin for the held painter.
 */
public record SelectSkinPayload(ResourceLocation skin) implements CustomPacketPayload
{
	public static final Type<SelectSkinPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Yabba.MOD_ID, "select_skin"));
	public static final StreamCodec<ByteBuf, SelectSkinPayload> STREAM_CODEC = ResourceLocation.STREAM_CODEC.map(SelectSkinPayload::new, SelectSkinPayload::skin);

	@Override
	public Type<SelectSkinPayload> type()
	{
		return TYPE;
	}

	public void handle(Player player)
	{
		ItemStack stack = player.getMainHandItem();

		if (stack.getItem() instanceof PainterItem && BuiltInRegistries.BLOCK.getOptional(skin).filter(BarrelSkin::isSelectable).isPresent())
		{
			stack.set(YabbaRegistry.SKIN, skin);
		}
	}
}
