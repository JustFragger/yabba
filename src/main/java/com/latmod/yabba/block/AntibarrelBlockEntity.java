package com.latmod.yabba.block;

import com.latmod.yabba.YabbaRegistry;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;

/**
 * The contents are only sent to players who open the menu.
 *
 * @author LatvianModder
 */
public class AntibarrelBlockEntity extends BlockEntity
{
	private static final Logger LOGGER = LogUtils.getLogger();

	private final AntibarrelStorage storage = new AntibarrelStorage(this::setChanged);

	public AntibarrelBlockEntity(BlockPos pos, BlockState state)
	{
		super(YabbaRegistry.ANTIBARREL_ENTITY.get(), pos, state);
	}

	public AntibarrelStorage getStorage()
	{
		return storage;
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries)
	{
		super.saveAdditional(tag, registries);

		if (storage.getTypes() > 0)
		{
			AntibarrelContents.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), storage.getContents())
					.resultOrPartial(error -> LOGGER.error("Could not save all items of the Antibarrel at {}: {}", worldPosition, error))
					.ifPresent(items -> tag.put("Items", items));
		}
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
	{
		super.loadAdditional(tag, registries);
		storage.setContents(!tag.contains("Items") ? AntibarrelContents.EMPTY : AntibarrelContents.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get("Items"))
				.resultOrPartial(error -> LOGGER.error("Could not load the Antibarrel at {}: {}", worldPosition, error))
				.orElse(AntibarrelContents.EMPTY));
	}

	@Override
	protected void applyImplicitComponents(DataComponentInput input)
	{
		super.applyImplicitComponents(input);
		storage.setContents(input.getOrDefault(YabbaRegistry.ANTIBARREL_CONTENTS, AntibarrelContents.EMPTY));
	}

	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder builder)
	{
		super.collectImplicitComponents(builder);

		if (storage.getTypes() > 0)
		{
			builder.set(YabbaRegistry.ANTIBARREL_CONTENTS, storage.getContents());
		}
	}

	@Override
	@SuppressWarnings("deprecation")
	public void removeComponentsFromTag(CompoundTag tag)
	{
		super.removeComponentsFromTag(tag);
		tag.remove("Items");
	}
}
