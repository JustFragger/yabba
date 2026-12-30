package com.latmod.yabba.client;

import com.latmod.yabba.block.BarrelSkin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The textures of a skin, taken from the model of its block.
 */
record SkinTextures(Map<Direction, Face> faces, TextureAtlasSprite particle, RenderType renderType)
{
	record Face(TextureAtlasSprite sprite, int tintIndex)
	{
	}

	/**
	 * Created again on each resource reload, because the sprites change. Chunks are built on several threads at once.
	 */
	static class Cache
	{
		private final Map<ResourceLocation, SkinTextures> map = new ConcurrentHashMap<>();

		SkinTextures get(ResourceLocation skin)
		{
			return map.computeIfAbsent(skin, SkinTextures::load);
		}
	}

	private static SkinTextures load(ResourceLocation skin)
	{
		BlockState state = BarrelSkin.getBlock(skin).defaultBlockState();
		BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
		TextureAtlasSprite particle = model.getParticleIcon(ModelData.EMPTY);
		List<BakedQuad> innerQuads = getQuads(model, state, null);
		Map<Direction, Face> faces = new EnumMap<>(Direction.class);

		for (Direction side : Direction.values())
		{
			Face face = findFace(getQuads(model, state, side), side);

			if (face == null)
			{
				face = findFace(innerQuads, side);
			}

			faces.put(side, face == null ? new Face(particle, -1) : face);
		}

		List<RenderType> renderTypes = model.getRenderTypes(state, RandomSource.create(42L), ModelData.EMPTY).asList();
		return new SkinTextures(faces, particle, renderTypes.isEmpty() ? RenderType.solid() : renderTypes.get(0));
	}

	private static List<BakedQuad> getQuads(BakedModel model, BlockState state, @Nullable Direction side)
	{
		return model.getQuads(state, side, RandomSource.create(42L), ModelData.EMPTY, null);
	}

	@Nullable
	private static Face findFace(List<BakedQuad> quads, Direction side)
	{
		for (BakedQuad quad : quads)
		{
			if (quad.getDirection() == side)
			{
				return new Face(quad.getSprite(), quad.getTintIndex());
			}
		}

		return null;
	}
}
