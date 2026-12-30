package com.latmod.yabba.net;

import com.latmod.yabba.Yabba;
import com.latmod.yabba.YabbaRegistry;
import com.latmod.yabba.block.BarrelShape;
import com.latmod.yabba.item.HammerItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Sent when the player selects a shape for the held hammer.
 */
public record SelectShapePayload(BarrelShape shape) implements CustomPacketPayload
{
	public static final Type<SelectShapePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Yabba.MOD_ID, "select_shape"));
	public static final StreamCodec<FriendlyByteBuf, SelectShapePayload> STREAM_CODEC = BarrelShape.STREAM_CODEC.map(SelectShapePayload::new, SelectShapePayload::shape);

	@Override
	public Type<SelectShapePayload> type()
	{
		return TYPE;
	}

	public void handle(Player player)
	{
		ItemStack stack = player.getMainHandItem();

		if (stack.getItem() instanceof HammerItem)
		{
			stack.set(YabbaRegistry.SHAPE, shape);
		}
	}
}
