package com.latmod.yabba.block;

import com.latmod.yabba.core.BarrelMath;
import com.latmod.yabba.core.RedstoneMode;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/**
 * What players can change on the settings screen. The hopper and redstone settings only matter with these upgrades.
 *
 * @param locked        the barrel remembers its item when it gets empty
 * @param alwaysDisplay the count and name are also visible when nobody looks at the barrel
 * @param displayBar    a bar is shown instead of the count
 */
public record BarrelSettings(boolean locked, boolean alwaysDisplay, boolean displayBar, boolean hopperUp, boolean hopperDown, boolean hopperCollect, RedstoneMode redstoneMode, int redstoneCount)
{
	public static final BarrelSettings DEFAULT = new BarrelSettings(false, false, false, true, true, false, RedstoneMode.GREATER_THAN_OR_EQUAL, 1);

	private static final Codec<RedstoneMode> MODE_CODEC = Codec.STRING.comapFlatMap(symbol -> {
		RedstoneMode mode = RedstoneMode.bySymbol(symbol);
		return mode == null ? DataResult.error(() -> "Unknown redstone mode: " + symbol) : DataResult.success(mode);
	}, mode -> mode.symbol);

	public static final Codec<BarrelSettings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.BOOL.optionalFieldOf("locked", DEFAULT.locked).forGetter(BarrelSettings::locked),
			Codec.BOOL.optionalFieldOf("always_display_data", DEFAULT.alwaysDisplay).forGetter(BarrelSettings::alwaysDisplay),
			Codec.BOOL.optionalFieldOf("display_bar", DEFAULT.displayBar).forGetter(BarrelSettings::displayBar),
			Codec.BOOL.optionalFieldOf("hopper_up", DEFAULT.hopperUp).forGetter(BarrelSettings::hopperUp),
			Codec.BOOL.optionalFieldOf("hopper_down", DEFAULT.hopperDown).forGetter(BarrelSettings::hopperDown),
			Codec.BOOL.optionalFieldOf("hopper_collect", DEFAULT.hopperCollect).forGetter(BarrelSettings::hopperCollect),
			MODE_CODEC.optionalFieldOf("redstone_mode", DEFAULT.redstoneMode).forGetter(BarrelSettings::redstoneMode),
			Codec.intRange(0, BarrelMath.MAX_ITEMS).optionalFieldOf("redstone_count", DEFAULT.redstoneCount).forGetter(BarrelSettings::redstoneCount)
	).apply(instance, BarrelSettings::new));

	public static final StreamCodec<FriendlyByteBuf, BarrelSettings> STREAM_CODEC = StreamCodec.of(BarrelSettings::write, BarrelSettings::read);

	public BarrelSettings
	{
		redstoneCount = Mth.clamp(redstoneCount, 0, BarrelMath.MAX_ITEMS);
	}

	private static void write(FriendlyByteBuf buf, BarrelSettings settings)
	{
		buf.writeBoolean(settings.locked);
		buf.writeBoolean(settings.alwaysDisplay);
		buf.writeBoolean(settings.displayBar);
		buf.writeBoolean(settings.hopperUp);
		buf.writeBoolean(settings.hopperDown);
		buf.writeBoolean(settings.hopperCollect);
		buf.writeEnum(settings.redstoneMode);
		buf.writeVarInt(settings.redstoneCount);
	}

	private static BarrelSettings read(FriendlyByteBuf buf)
	{
		return new BarrelSettings(buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readEnum(RedstoneMode.class), buf.readVarInt());
	}

	public BarrelSettings withLocked(boolean value)
	{
		return value == locked ? this : new BarrelSettings(value, alwaysDisplay, displayBar, hopperUp, hopperDown, hopperCollect, redstoneMode, redstoneCount);
	}
}
