package com.latmod.yabba.net;

import com.latmod.yabba.Yabba;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Opens the settings of a barrel. The server decides this, so that mods which protect blocks can prevent it.
 */
public record OpenBarrelSettingsPayload(BlockPos pos) implements CustomPacketPayload
{
	public static final Type<OpenBarrelSettingsPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Yabba.MOD_ID, "open_barrel_settings"));
	public static final StreamCodec<ByteBuf, OpenBarrelSettingsPayload> STREAM_CODEC = BlockPos.STREAM_CODEC.map(OpenBarrelSettingsPayload::new, OpenBarrelSettingsPayload::pos);

	@Override
	public Type<OpenBarrelSettingsPayload> type()
	{
		return TYPE;
	}
}
