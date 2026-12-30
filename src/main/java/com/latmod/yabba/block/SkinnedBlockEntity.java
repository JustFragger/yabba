package com.latmod.yabba.block;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Nameable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;

import javax.annotation.Nullable;

/**
 * @author LatvianModder
 */
public abstract class SkinnedBlockEntity extends BlockEntity implements Nameable
{
	public static final ModelProperty<ResourceLocation> SKIN_PROPERTY = new ModelProperty<>();

	private ResourceLocation skin = BarrelSkin.DEFAULT;
	@Nullable
	private Component customName;

	protected SkinnedBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state)
	{
		super(type, pos, state);
	}

	public ResourceLocation getSkin()
	{
		return skin;
	}

	public void setSkin(ResourceLocation newSkin)
	{
		if (skin.equals(newSkin))
		{
			return;
		}

		skin = newSkin;

		if (level == null)
		{
			return;
		}

		if (level.isClientSide)
		{
			requestModelDataUpdate();
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
		}
		else
		{
			dataChanged();
		}
	}

	@Override
	public Component getName()
	{
		return customName == null ? getBlockState().getBlock().getName() : customName;
	}

	@Nullable
	@Override
	public Component getCustomName()
	{
		return customName;
	}

	/**
	 * The name given to the item in an anvil, only kept for when the block is broken again.
	 */
	void setCustomName(@Nullable Component name)
	{
		customName = name;
		setChanged();
	}

	protected void dataChanged()
	{
		setChanged();

		if (level != null && !level.isClientSide)
		{
			// The game sends this once per tick at most, no matter how often the data changes
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	public ModelData getModelData()
	{
		return ModelData.builder().with(SKIN_PROPERTY, skin).build();
	}

	@Override
	public CompoundTag getUpdateTag()
	{
		CompoundTag tag = saveWithoutMetadata();
		tag.putString(BarrelSkin.KEY, skin.toString()); // Clients ignore empty tags, so without this they wouldn't notice an emptied barrel
		return tag;
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket()
	{
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);

		if (!skin.equals(BarrelSkin.DEFAULT))
		{
			tag.putString(BarrelSkin.KEY, skin.toString());
		}

		if (customName != null)
		{
			tag.putString("CustomName", Component.Serializer.toJson(customName));
		}
	}

	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);
		setSkin(BarrelSkin.load(tag));
		customName = tag.contains("CustomName") ? Component.Serializer.fromJson(tag.getString("CustomName")) : null;
	}
}
