package snownee.lychee.client.pip;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockModelLighter;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import snownee.lychee.client.gui.BlockVolume;
import snownee.lychee.client.gui.GuiGameElement;
import snownee.lychee.client.gui.GuiTintGetter;

/**
 * Draws a whole {@link BlockVolume} into one offscreen texture, so a multi-block GUI element costs one PIP and one
 * render pass instead of one per block. The approach (fake {@link BlockAndTintGetter}, {@link ModelBlockRenderer}
 * submitting every quad as custom geometry, one texture shared by all blocks) follows SpaceFold's
 * {@code VoxelRoomRenderer}.
 * <p>
 * Special models of non-model blocks are submitted through the game's feature render dispatcher, exactly like
 * {@code VoxelRoomRenderer} does. Block entities are not supported because a GUI volume only carries block states.
 * <p>
 * The {@link BlockVolume#particles() particle sprites} of the volume are drawn last, as camera-facing quads in the same
 * texture, so they are placed in 3D: the input block can hide them and they follow the isometric rotation.
 */
public class VoxelElementRenderer extends PictureInPictureRenderer<VoxelElementRenderState> {
	private static final BlockDisplayContext DISPLAY_CONTEXT = BlockDisplayContext.create();
	private static final int LIGHT = 0xF000F0;

	private final Map<ChunkSectionLayer, List<Quad>> quadBatches = new EnumMap<>(ChunkSectionLayer.class);
	private @Nullable ModelBlockRenderer blockRenderer;
	private @Nullable BlockModelRenderState specialRenderState;
	private @Nullable ContentKey cachedContentKey;

	@Override
	public Class<VoxelElementRenderState> getRenderStateClass() {
		return VoxelElementRenderState.class;
	}

	@Override
	protected boolean textureIsReadyToBlit(VoxelElementRenderState state) {
		return contentKey(state).equals(cachedContentKey);
	}

	@Override
	protected void renderToTexture(VoxelElementRenderState state, PoseStack poseStack, SubmitNodeCollector collector) {
		cachedContentKey = contentKey(state);
		Minecraft minecraft = Minecraft.getInstance();
		minecraft.gameRenderer.lighting().setupFor(Lighting.Entry.ITEMS_FLAT);
		if (blockRenderer == null) {
			blockRenderer = new ModelBlockRenderer(true, true, minecraft.getBlockColors());
		}
		if (specialRenderState == null) {
			specialRenderState = new BlockModelRenderState();
		}
		BlockVolume volume = state.volume();
		poseStack.translate(state.offsetX(), state.offsetY(), state.offsetZ());
		poseStack.mulPose(new Matrix4f().rotation(GuiGameElement.createBlockRotation()));
		poseStack.translate(-volume.pivotX(), -volume.pivotY(), -volume.pivotZ());

		BlockAndTintGetter blockGetter = new VolumeBlockGetter(volume);
		BlockStateModelSet modelSet = minecraft.getModelManager().getBlockStateModelSet();
		// QuadInstance instances are reused by the model renderer for every quad, so the values have to be copied out
		// of them before they can be submitted, since the custom geometry is only rendered after this method returns
		BlockQuadOutput output = (x, y, z, quad, instance) -> quadBatches
				.computeIfAbsent(quad.materialInfo().layer(), $ -> new ArrayList<>())
				.add(new Quad(x, y, z, quad, copyInstance(instance)));

		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		BlockModelLighter.enableCaching();
		try {
			for (int y = 0; y < volume.sizeY(); y++) {
				for (int z = 0; z < volume.sizeZ(); z++) {
					for (int x = 0; x < volume.sizeX(); x++) {
						BlockState blockState = volume.get(x, y, z);
						if (blockState.isAir()) {
							continue;
						}
						pos.set(x, y, z);
						if (blockState.getRenderShape() == RenderShape.MODEL) {
							blockRenderer.tesselateBlock(
									output,
									x,
									y,
									z,
									blockGetter,
									pos,
									blockState,
									modelSet.get(blockState),
									blockState.getSeed(pos));
						} else {
							minecraft.getEntityRenderDispatcher().blockModelResolver.update(specialRenderState, blockState, DISPLAY_CONTEXT);
							if (specialRenderState.isEmpty()) {
								continue;
							}
							poseStack.pushPose();
							poseStack.translate(x, y, z);
							specialRenderState.submit(poseStack, collector, LIGHT, OverlayTexture.NO_OVERLAY, 0);
							poseStack.popPose();
						}
					}
				}
			}
		} finally {
			BlockModelLighter.clearCache();
		}

		quadBatches.forEach((layer, quads) -> submitQuads(collector, poseStack, renderType(layer), quads));
		quadBatches.clear();
		renderParticles(volume, poseStack, collector);
	}

	private static QuadInstance copyInstance(QuadInstance instance) {
		QuadInstance copy = new QuadInstance();
		for (int i = 0; i < 4; i++) {
			copy.setColor(i, instance.getColor(i));
			copy.setLightCoords(i, instance.getLightCoords(i));
		}
		copy.setOverlayCoords(OverlayTexture.NO_OVERLAY);
		return copy;
	}

	/**
	 * Submits a batch of quads as one custom geometry, so all quads of a render type share one draw. The submitted
	 * geometry is drawn later, which is why the per-quad offset is applied with a local {@link PoseStack} instead of the
	 * volume's pose.
	 */
	private static void submitQuads(SubmitNodeCollector collector, PoseStack poseStack, RenderType renderType, List<Quad> quads) {
		collector.submitCustomGeometry(poseStack, renderType, (pose, consumer) -> {
			PoseStack local = new PoseStack();
			local.last().set(pose);
			for (Quad quad : quads) {
				local.pushPose();
				local.translate(quad.x(), quad.y(), quad.z());
				consumer.putBakedQuad(local.last(), quad.quad(), quad.instance());
				local.popPose();
			}
		});
	}

	/**
	 * Draws the particle sprites of the volume. Every sprite is emitted as a camera-facing quad centered at its block
	 * position, so it takes part in the volume's depth and can be hidden by the blocks in front of it. The quads are
	 * emitted in the view space of the picture-in-picture pass, which is why the sprite centers are transformed here
	 * instead of pushing a translated pose: the pose is rotated, and a rotated quad would not face the camera.
	 */
	private void renderParticles(BlockVolume volume, PoseStack poseStack, SubmitNodeCollector collector) {
		List<BlockVolume.Particle> particles = volume.particles();
		if (particles.isEmpty()) {
			return;
		}
		collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(TextureAtlas.LOCATION_PARTICLES), (pose, consumer) -> {
			Matrix4f matrix = pose.pose();
			Vector3f scratch = new Vector3f();
			// the pose is a uniform scale, so the length of its X axis is the number of texture pixels per block
			float pixelsPerBlock = Mth.sqrt(matrix.m00() * matrix.m00() + matrix.m01() * matrix.m01() + matrix.m02() * matrix.m02());
			for (BlockVolume.Particle particle : particles) {
				matrix.transformPosition(particle.x(), particle.y(), particle.z(), scratch);
				float half = particle.size() * 0.5F * pixelsPerBlock;
				float left = scratch.x - half;
				float right = scratch.x + half;
				float bottom = scratch.y - half;
				float top = scratch.y + half;
				float z = scratch.z;
				TextureAtlasSprite sprite = particle.sprite();
				int color = particle.color();
				particleVertex(consumer, left, bottom, z, sprite.getU0(), sprite.getV1(), color);
				particleVertex(consumer, left, top, z, sprite.getU0(), sprite.getV0(), color);
				particleVertex(consumer, right, top, z, sprite.getU1(), sprite.getV0(), color);
				particleVertex(consumer, right, bottom, z, sprite.getU1(), sprite.getV1(), color);
			}
		});
	}

	private static void particleVertex(VertexConsumer consumer, float x, float y, float z, float u, float v, int color) {
		consumer.addVertex(x, y, z)
				.setUv(u, v)
				.setColor(color)
				.setLight(LIGHT)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setNormal(0, 0, 1);
	}

	@Override
	protected float getTranslateY(int height, int guiScale) {
		return height / 2.0F;
	}

	@Override
	protected String getTextureLabel() {
		return "voxel_element";
	}

	private static RenderType renderType(ChunkSectionLayer layer) {
		return layer == ChunkSectionLayer.TRANSLUCENT ? Sheets.translucentBlockItemSheet() : Sheets.cutoutBlockItemSheet();
	}

	private static ContentKey contentKey(VoxelElementRenderState state) {
		BlockVolume volume = state.volume();
		return new ContentKey(
				List.copyOf(volume.blocks()),
				List.copyOf(volume.particles()),
				volume.sizeX(),
				volume.sizeY(),
				volume.sizeZ(),
				volume.pivotX(),
				volume.pivotY(),
				volume.pivotZ(),
				state.offsetX(),
				state.offsetY(),
				state.offsetZ(),
				state.scale());
	}

	private record Quad(float x, float y, float z, BakedQuad quad, QuadInstance instance) {
	}

	private record ContentKey(
			List<BlockState> blocks,
			List<BlockVolume.Particle> particles,
			int sizeX,
			int sizeY,
			int sizeZ,
			float pivotX,
			float pivotY,
			float pivotZ,
			float offsetX,
			float offsetY,
			float offsetZ,
			float scale) {
	}

	private record VolumeBlockGetter(BlockVolume volume) implements BlockAndTintGetter {
		@Override
		public CardinalLighting cardinalLighting() {
			return CardinalLighting.DEFAULT;
		}

		@Override
		public LevelLightEngine getLightEngine() {
			return LevelLightEngine.EMPTY;
		}

		@Override
		public int getBrightness(LightLayer layer, BlockPos pos) {
			return 15;
		}

		@Override
		public int getBlockTint(BlockPos pos, ColorResolver color) {
			return GuiTintGetter.getTint(color);
		}

		@Override
		public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
			return null;
		}

		@Override
		public BlockState getBlockState(BlockPos pos) {
			int x = pos.getX();
			int y = pos.getY();
			int z = pos.getZ();
			if (x < 0 || y < 0 || z < 0 || x >= volume.sizeX() || y >= volume.sizeY() || z >= volume.sizeZ()) {
				return Blocks.AIR.defaultBlockState();
			}
			return volume.get(x, y, z);
		}

		@Override
		public FluidState getFluidState(BlockPos pos) {
			return Fluids.EMPTY.defaultFluidState();
		}

		@Override
		public int getHeight() {
			return volume.sizeY();
		}

		@Override
		public int getMinY() {
			return 0;
		}
	}
}
