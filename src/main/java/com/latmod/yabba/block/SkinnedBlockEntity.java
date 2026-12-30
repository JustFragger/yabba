package com.latmod.yabba.block;

import com.latmod.yabba.YabbaRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

/**
 * @author LatvianModder
 */
public abstract class SkinnedBlockEntity extends BlockEntity
{
	public static final ModelProperty<ResourceLocation> SKIN_PROPERTY = new ModelProperty<>();

	private ResourceLocation skin = BarrelSkin.DEFAULT;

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
	public CompoundTag getUpdateTag(HolderLookup.Provider registries)
	{
		CompoundTag tag = saveCustomOnly(registries);
		tag.putString("Skin", skin.toString()); // Clients ignore empty tags, so without this they wouldn't notice an emptied barrel
		return tag;
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket()
	{
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries)
	{
		super.saveAdditional(tag, registries);

		if (!skin.equals(BarrelSkin.DEFAULT))
		{
			tag.putString("Skin", skin.toString());
		}
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
	{
		super.loadAdditional(tag, registries);
		ResourceLocation loaded = tag.contains("Skin") ? ResourceLocation.tryParse(tag.getString("Skin")) : null;
		setSkin(loaded == null ? BarrelSkin.DEFAULT : loaded);
	}

	@Override
	protected void applyImplicitComponents(DataComponentInput input)
	{
		super.applyImplicitComponents(input);
		setSkin(input.getOrDefault(YabbaRegistry.SKIN, BarrelSkin.DEFAULT));
	}

	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder builder)
	{
		super.collectImplicitComponents(builder);

		if (!skin.equals(BarrelSkin.DEFAULT))
		{
			builder.set(YabbaRegistry.SKIN, skin);
		}
	}

	@Override
	@SuppressWarnings("deprecation")
	public void removeComponentsFromTag(CompoundTag tag)
	{
		super.removeComponentsFromTag(tag);
		tag.remove("Skin");
	}
}
