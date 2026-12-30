package com.latmod.yabba.net;

import com.latmod.yabba.Yabba;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Opens the list of barrels that are connected to a connector.
 */
public record OpenConnectorPayload(BlockPos pos, List<BlockPos> barrels) implements CustomPacketPayload
{
	public static final Type<OpenConnectorPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Yabba.MOD_ID, "open_connector"));
	public static final StreamCodec<ByteBuf, OpenConnectorPayload> STREAM_CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, OpenConnectorPayload::pos,
			BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list()), OpenConnectorPayload::barrels,
			OpenConnectorPayload::new
	);

	@Override
	public Type<OpenConnectorPayload> type()
	{
		return TYPE;
	}
}
