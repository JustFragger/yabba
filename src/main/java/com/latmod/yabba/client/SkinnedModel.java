package com.latmod.yabba.client;

import com.latmod.yabba.block.BarrelSkin;
import com.latmod.yabba.block.SkinnedBlock;
import com.latmod.yabba.block.SkinnedBlockEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.data.ModelData;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Replaces the oak planks of a shape with the textures of the skin.
 * The shape models mark faces that show the skin with a tint index, the front and the metal bands don't have one.
 */
class SkinnedModel extends BakedModelWrapper<BakedModel>
{
	private record Key(ResourceLocation skin, @Nullable Direction side)
	{
	}

	private final BlockState state;
	private final SkinTextures.Cache textures;
	private final Map<Key, List<BakedQuad>> skinQuads = new ConcurrentHashMap<>();
	private final Map<ResourceLocation, SkinnedItemModel> itemModels = new ConcurrentHashMap<>();

	SkinnedModel(BakedModel original, BlockState state, SkinTextures.Cache textures)
	{
		super(original);
		this.state = state;
		this.textures = textures;
	}

	private static ResourceLocation getSkin(ModelData data)
	{
		return Objects.requireNonNullElse(data.get(SkinnedBlockEntity.SKIN_PROPERTY), BarrelSkin.DEFAULT);
	}

	SkinTextures getTextures(ResourceLocation skin)
	{
		return textures.get(skin);
	}

	SkinnedItemModel getItemModel(ResourceLocation skin)
	{
		return itemModels.computeIfAbsent(skin, s -> new SkinnedItemModel(this, s));
	}

	@Override
	public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand)
	{
		return getQuads(state, side, rand, ModelData.EMPTY, null);
	}

	@Override
	public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand, ModelData data, @Nullable RenderType renderType)
	{
		ResourceLocation skin = getSkin(data);
		List<BakedQuad> quads = new ArrayList<>();

		if (renderType == null || renderType == textures.get(skin).renderType())
		{
			quads.addAll(getSkinQuads(skin, side));
		}

		if (renderType == null || renderType == RenderType.cutout())
		{
			quads.addAll(getFrontQuads(side));
		}

		return quads;
	}

	@Override
	public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data)
	{
		return ChunkRenderTypeSet.of(textures.get(getSkin(data)).renderType(), RenderType.cutout());
	}

	@Override
	public TextureAtlasSprite getParticleIcon(ModelData data)
	{
		return textures.get(getSkin(data)).particle();
	}

	private List<BakedQuad> getOriginalQuads(@Nullable Direction side)
	{
		return originalModel.getQuads(state, side, RandomSource.create(42L), ModelData.EMPTY, null);
	}

	List<BakedQuad> getFrontQuads(@Nullable Direction side)
	{
		return getOriginalQuads(side).stream().filter(quad -> !quad.isTinted()).toList();
	}

	List<BakedQuad> getSkinQuads(ResourceLocation skin, @Nullable Direction side)
	{
		return skinQuads.computeIfAbsent(new Key(skin, side), key -> {
			SkinTextures skinTextures = textures.get(skin);
			return getOriginalQuads(side).stream().filter(BakedQuad::isTinted).map(quad -> retexture(quad, skinTextures)).toList();
		});
	}

	private BakedQuad retexture(BakedQuad quad, SkinTextures skinTextures)
	{
		SkinTextures.Face face = skinTextures.faces().get(toModelSide(quad.getDirection()));
		TextureAtlasSprite from = quad.getSprite();
		int[] vertices = quad.getVertices().clone();

		for (int i = IQuadTransformer.UV0; i < vertices.length; i += IQuadTransformer.STRIDE)
		{
			float u = from.getUOffset(Float.intBitsToFloat(vertices[i]));
			float v = from.getVOffset(Float.intBitsToFloat(vertices[i + 1]));
			vertices[i] = Float.floatToRawIntBits(face.sprite().getU(u));
			vertices[i + 1] = Float.floatToRawIntBits(face.sprite().getV(v));
		}

		return new BakedQuad(vertices, face.tintIndex(), quad.getDirection(), face.sprite(), quad.isShade(), quad.hasAmbientOcclusion());
	}

	/**
	 * Undoes the rotation of the block, so that the skin turns with it. Models face north.
	 */
	private Direction toModelSide(Direction side)
	{
		if (side.getAxis() == Direction.Axis.Y)
		{
			return side;
		}

		for (Direction facing = state.getValue(SkinnedBlock.FACING); facing != Direction.NORTH; facing = facing.getCounterClockWise())
		{
			side = side.getCounterClockWise();
		}

		return side;
	}
}
