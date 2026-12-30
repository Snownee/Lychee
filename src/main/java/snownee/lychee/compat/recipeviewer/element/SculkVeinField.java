package snownee.lychee.compat.recipeviewer.element;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import snownee.lychee.client.gui.BlockVolume;

/**
 * Holds the animated sculk vein field of the sculk spreading category. The field creeps out of the cell at the upper
 * left corner of the volume, sweeps to the opposite corner, holds for a moment, is wiped away in the same order and
 * repeats. Every cell is announced by a sculk charge particle, and a sculk charge pop particle is drawn when it
 * appears. The center cell carries the input block, so its vein is omitted, but the wave releases its particles on the
 * visible faces of the input block's shape when it reaches it.
 * <p>
 * One instance owns one {@link BlockVolume} and mutates it across frames, so a widget only builds its volume once and
 * then only rewrites the cells whose visibility changed. The particles are stored in the volume as well, so they are
 * rendered in 3D inside the volume texture rather than being overlaid by the GUI.
 */
public final class SculkVeinField {
	public static final int GRID_SIZE = 5;
	public static final int MARGIN = GRID_SIZE / 2;
	/**
	 * GUI pixels per block.
	 */
	public static final float SCALE = 13;
	private static final BlockState VEIN = Blocks.SCULK_VEIN.defaultBlockState()
			.setValue(MultifaceBlock.getFaceProperty(Direction.UP), true);
	private static final BlockState AIR = Blocks.AIR.defaultBlockState();
	private static final float PIVOT_X = MARGIN + 0.5F;
	private static final float PIVOT_Y = 1.5F;
	private static final float PIVOT_Z = MARGIN + 0.5F;
	/**
	 * Top face of the vein layer, where the particles of every cell sit.
	 */
	private static final float FLOOR_Y = 1.0F;
	/**
	 * Top face of the input block standing on the center cell.
	 */
	private static final float INPUT_TOP_Y = 2.0F;
	/**
	 * Faces of the input block the fixed isometric view can see: the top and the two faces towards the viewer. Only
	 * these faces release particles, because a particle on a face turned away from the viewer would be hidden by the
	 * block.
	 */
	private static final Direction[] VISIBLE_FACES = {Direction.UP, Direction.EAST, Direction.SOUTH};
	/**
	 * Distance from the upper-left cell to the opposite corner, which is the longest distance a cell can have from the
	 * start of the wave.
	 */
	private static final float MAX_DISTANCE = Mth.sqrt(MARGIN * MARGIN * 8);
	/**
	 * Time a sculk charge particle takes to rise before the vein of its cell appears.
	 */
	private static final long CHARGE_MS = 280L;
	private static final long SPREAD_MS = 1300L;
	private static final long HOLD_MS = 1100L;
	private static final long RETRACT_MS = 900L;
	private static final long HOLD_END_MS = SPREAD_MS + HOLD_MS;
	private static final long PERIOD_MS = HOLD_END_MS + RETRACT_MS;
	private static final long JITTER_MS = 90L;
	private static final long POP_MS = 260L;
	private static final float CHARGE_RISE = 0.45F;
	private static final float CHARGE_DRIFT = 0.08F;
	private static final float CHARGE_SIZE = 0.55F;
	private static final float POP_SIZE = 0.6F;
	/**
	 * Average number of particle pairs per block face on the input block, scaled by the area of the face and capped.
	 */
	private static final float FACE_PARTICLES_PER_BLOCK = 3.0F;
	private static final int MAX_PARTICLES_PER_FACE = 4;
	/**
	 * Window in which the particles of the input block's faces start, so they do not all appear at once.
	 */
	private static final long CENTER_STAGGER_MS = 160L;
	private static final Identifier[] CHARGE_SPRITES = {
			Identifier.withDefaultNamespace("sculk_charge_0"),
			Identifier.withDefaultNamespace("sculk_charge_1"),
			Identifier.withDefaultNamespace("sculk_charge_2"),
			Identifier.withDefaultNamespace("sculk_charge_3"),
			Identifier.withDefaultNamespace("sculk_charge_4"),
			Identifier.withDefaultNamespace("sculk_charge_5"),
			Identifier.withDefaultNamespace("sculk_charge_6")
	};
	private static final Identifier[] POP_SPRITES = {
			Identifier.withDefaultNamespace("sculk_charge_pop_0"),
			Identifier.withDefaultNamespace("sculk_charge_pop_1"),
			Identifier.withDefaultNamespace("sculk_charge_pop_2"),
			Identifier.withDefaultNamespace("sculk_charge_pop_3")
	};

	private final BlockVolume volume;
	/**
	 * Last applied visibility of the bottom layer, indexed by {@code x + GRID_SIZE * z}.
	 */
	private final boolean[] visible = new boolean[GRID_SIZE * GRID_SIZE];
	private BlockState inputBlock = AIR;
	private List<FacePatch> inputPatches = List.of();

	public SculkVeinField() {
		// the pivot is the center of the input block, so the block stays where the regular input block element would be
		volume = new BlockVolume(GRID_SIZE, 2, GRID_SIZE).pivot(PIVOT_X, PIVOT_Y, PIVOT_Z);
	}

	public BlockVolume volume() {
		return volume;
	}

	/**
	 * The field is a 5x5x2 volume: one layer of {@code minecraft:sculk_vein} blocks (UP face only) and the input block
	 * standing on top of the center cell. The vein top faces form the floor the input block stands on, so the center
	 * vein is left out to keep its plane from z-fighting with the bottom face of the input block.
	 * <p>
	 * Only the cells whose visibility changed are rewritten, so the volume content is stable while the wave holds, and
	 * the picture-in-picture texture of the renderer is reused.
	 */
	public void update(BlockState blockState, long time) {
		long phase = Math.floorMod(time, PERIOD_MS);
		for (int z = 0; z < GRID_SIZE; z++) {
			for (int x = 0; x < GRID_SIZE; x++) {
				boolean center = x == MARGIN && z == MARGIN;
				boolean visibleNow = !center && isVisible(phase, x - MARGIN, z - MARGIN);
				int index = x + GRID_SIZE * z;
				if (visibleNow != visible[index]) {
					visible[index] = visibleNow;
					volume.set(x, 0, z, visibleNow ? VEIN : AIR);
				}
			}
		}
		BlockState rotated = blockState.rotate(Rotation.CLOCKWISE_180);
		if (rotated != inputBlock) {
			inputBlock = rotated;
			volume.set(MARGIN, 1, MARGIN, rotated);
			inputPatches = computeInputPatches(rotated);
		}
		updateParticles(phase, Math.floorDiv(time, PERIOD_MS));
	}

	/**
	 * Fills the particle sprites of the volume for this frame: a sculk charge rises out of its cell and drifts away
	 * from the middle of the field, and a sculk charge pop marks the cell right before its vein appears. The center
	 * cell is the input block, so instead of one particle on the floor it scatters a few particles over every visible
	 * face of the block's shape, each just outside that face. Their positions and start times are drawn from the cycle
	 * number, which keeps them stable during one wave but changes where they appear from wave to wave. The sprites are
	 * stored in the volume, so the element renderer draws them in 3D with the field instead of the GUI overlaying them
	 * as flat images.
	 */
	private void updateParticles(long phase, long cycle) {
		List<BlockVolume.Particle> particles = volume.particles();
		particles.clear();
		if (phase >= HOLD_END_MS) {
			return;
		}
		TextureAtlas atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES);
		for (int dz = -MARGIN; dz <= MARGIN; dz++) {
			for (int dx = -MARGIN; dx <= MARGIN; dx++) {
				long chargeAge = phase - chargeStart(dx, dz);
				if (dx == 0 && dz == 0) {
					for (int patchIndex = 0; patchIndex < inputPatches.size(); patchIndex++) {
						FacePatch patch = inputPatches.get(patchIndex);
						for (int i = 0; i < patch.count(); i++) {
							int seed = patchIndex * MAX_PARTICLES_PER_FACE + i;
							long start = chargeStart(0, 0) + (long) (rand(cycle, seed, 3) * CENTER_STAGGER_MS);
							long age = phase - start;
							if (age >= 0 && age < CHARGE_MS) {
								particles.add(centerChargeParticle(atlas, patch, cycle, seed, age));
							} else if (age >= CHARGE_MS && age < CHARGE_MS + POP_MS) {
								particles.add(centerPopParticle(atlas, patch, cycle, seed, age - CHARGE_MS));
							}
						}
					}
				} else if (chargeAge >= 0 && chargeAge < CHARGE_MS) {
					particles.add(chargeParticle(atlas, dx, dz, chargeAge));
				} else if (chargeAge >= CHARGE_MS && chargeAge < CHARGE_MS + POP_MS) {
					long popAge = chargeAge - CHARGE_MS;
					particles.add(popParticle(atlas, dx, dz, popAge));
				}
			}
		}
	}

	private static BlockVolume.Particle chargeParticle(TextureAtlas atlas, int dx, int dz, long age) {
		float progress = age / (float) CHARGE_MS;
		float drift = CHARGE_DRIFT * progress;
		float length = Mth.sqrt(dx * dx + dz * dz);
		// the charge of the input block has no cell direction to drift along, so it rises straight up out of the block
		float driftX = length == 0 ? 0 : dx / length * drift;
		float driftZ = length == 0 ? 0 : dz / length * drift;
		int alpha = Math.round(255 * (1.0F - progress * progress));
		int frame = Math.min(CHARGE_SPRITES.length - 1, (int) (progress * CHARGE_SPRITES.length));
		return new BlockVolume.Particle(
				dx + PIVOT_X + driftX,
				FLOOR_Y + CHARGE_RISE * progress,
				dz + PIVOT_Z + driftZ,
				CHARGE_SIZE,
				ARGB.white(alpha),
				atlas.getSprite(CHARGE_SPRITES[frame]));
	}

	private static BlockVolume.Particle popParticle(TextureAtlas atlas, int dx, int dz, long age) {
		float progress = age / (float) POP_MS;
		int alpha = Math.round(255 * (1.0F - progress));
		int frame = Math.min(POP_SPRITES.length - 1, (int) (progress * POP_SPRITES.length));
		float size = POP_SIZE + 0.3F * progress;
		return new BlockVolume.Particle(
				dx + PIVOT_X,
				FLOOR_Y,
				dz + PIVOT_Z,
				size,
				ARGB.white(alpha),
				atlas.getSprite(POP_SPRITES[frame]));
	}

	/**
	 * The charge of the input block rises out of the face it belongs to instead of out of a vein cell. It has no cell
	 * direction to drift along, so it rises straight up.
	 */
	private static BlockVolume.Particle centerChargeParticle(
			TextureAtlas atlas,
			FacePatch patch,
			long cycle,
			int seed,
			long age) {
		Sample sample = sample(patch, cycle, seed);
		float progress = age / (float) CHARGE_MS;
		float size = CHARGE_SIZE * sample.sizeScale;
		float lift = size * 0.5F;
		Direction face = patch.face;
		int alpha = Math.round(255 * (1.0F - progress * progress));
		int frame = Math.min(CHARGE_SPRITES.length - 1, (int) (progress * CHARGE_SPRITES.length));
		return new BlockVolume.Particle(
				sample.x + face.getStepX() * lift,
				sample.y + face.getStepY() * lift + CHARGE_RISE * progress,
				sample.z + face.getStepZ() * lift,
				size,
				ARGB.white(alpha),
				atlas.getSprite(CHARGE_SPRITES[frame]));
	}

	private static BlockVolume.Particle centerPopParticle(
			TextureAtlas atlas,
			FacePatch patch,
			long cycle,
			int seed,
			long age) {
		Sample sample = sample(patch, cycle, seed);
		float progress = age / (float) POP_MS;
		int alpha = Math.round(255 * (1.0F - progress));
		int frame = Math.min(POP_SPRITES.length - 1, (int) (progress * POP_SPRITES.length));
		float size = (POP_SIZE + 0.3F * progress) * sample.sizeScale;
		float lift = size * 0.5F;
		Direction face = patch.face;
		return new BlockVolume.Particle(
				sample.x + face.getStepX() * lift,
				sample.y + face.getStepY() * lift,
				sample.z + face.getStepZ() * lift,
				size,
				ARGB.white(alpha),
				atlas.getSprite(POP_SPRITES[frame]));
	}

	/**
	 * Picks a stable pseudo-random point and size scale on a face patch for the given wave cycle and particle. The
	 * point is spread with a golden-ratio sequence so several particles of one face do not pile up, then jittered by the
	 * cycle so each wave looks a little different.
	 */
	private static Sample sample(FacePatch patch, long cycle, int seed) {
		float u = fract(rand(cycle, seed, 0) + seed * 0.6180339F);
		float v = fract(rand(cycle, seed, 1) + seed * 0.381966F);
		float x;
		float y;
		float z;
		switch (patch.face) {
			case EAST -> {
				x = patch.maxX;
				z = Mth.lerp(u, patch.minZ, patch.maxZ);
				y = Mth.lerp(v, patch.minY, patch.maxY);
			}
			case UP -> {
				x = Mth.lerp(u, patch.minX, patch.maxX);
				z = Mth.lerp(v, patch.minZ, patch.maxZ);
				y = patch.maxY;
			}
			case SOUTH -> {
				x = Mth.lerp(u, patch.minX, patch.maxX);
				y = Mth.lerp(v, patch.minY, patch.maxY);
				z = patch.maxZ;
			}
			default -> throw new IllegalArgumentException("Face patch is not visible: " + patch.face);
		}
		float sizeScale = 0.8F + 0.35F * rand(cycle, seed, 2);
		return new Sample(x, y, z, sizeScale);
	}

	private static float fract(float value) {
		return value - Mth.floor(value);
	}

	/**
	 * A cheap deterministic hash used instead of {@link java.util.Random}, so a particle keeps its position while a
	 * frame only changes its animation progress.
	 */
	private static float rand(long cycle, int seed, int salt) {
		long hash = cycle * 0x9E3779B97F4A7C15L + seed * 0xBF58476D1CE4E5B9L + salt;
		hash ^= hash >>> 30;
		hash *= 0xBF58476D1CE4E5B9L;
		hash ^= hash >>> 27;
		hash *= 0x94D049BB133111EBL;
		hash ^= hash >>> 31;
		return (hash >>> 40) / (float) (1 << 24);
	}

	/**
	 * Collects the visible faces of the input block's shape as patches, with the coordinates already moved into the
	 * volume. A shape without any visible face (such as a block without collision shape) falls back to the top of the
	 * center cell.
	 */
	private static List<FacePatch> computeInputPatches(BlockState rotated) {
		VoxelShape shape = rotated.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
		List<AABB> boxes = shape.toAabbs();
		List<FacePatch> patches = new ArrayList<>(VISIBLE_FACES.length);
		for (Direction face : VISIBLE_FACES) {
			AABB best = null;
			double bestArea = -1;
			for (AABB box : boxes) {
				if (!isFaceExposed(box, boxes, face)) {
					continue;
				}
				double area = faceArea(box, face);
				if (area > bestArea) {
					bestArea = area;
					best = box;
				}
			}
			if (best == null) {
				continue;
			}
			patches.add(new FacePatch(
					face,
					MARGIN + (float) best.minX,
					MARGIN + (float) best.maxX,
					1 + (float) best.minY,
					1 + (float) best.maxY,
					MARGIN + (float) best.minZ,
					MARGIN + (float) best.maxZ,
					(float) bestArea));
		}
		if (patches.isEmpty()) {
			patches.add(new FacePatch(Direction.UP, PIVOT_X, PIVOT_X, INPUT_TOP_Y, INPUT_TOP_Y, PIVOT_Z, PIVOT_Z, 0));
		}
		return patches;
	}

	/**
	 * Whether the face of a box in a direction is not covered by another box of the same shape. {@code getFaceShape}
	 * cannot be used for this, because it returns the whole shape for a full block instead of the face itself.
	 */
	private static boolean isFaceExposed(AABB box, List<AABB> boxes, Direction face) {
		double x = (box.minX + box.maxX) * 0.5 + face.getStepX() * 1.0E-3;
		double y = (box.minY + box.maxY) * 0.5 + face.getStepY() * 1.0E-3;
		double z = (box.minZ + box.maxZ) * 0.5 + face.getStepZ() * 1.0E-3;
		for (AABB other : boxes) {
			if (other != box
					&& x > other.minX && x < other.maxX
					&& y > other.minY && y < other.maxY
					&& z > other.minZ && z < other.maxZ) {
				return false;
			}
		}
		return true;
	}

	private static double faceArea(AABB box, Direction face) {
		return switch (face.getAxis()) {
			case X -> (box.maxY - box.minY) * (box.maxZ - box.minZ);
			case Y -> (box.maxX - box.minX) * (box.maxZ - box.minZ);
			case Z -> (box.maxX - box.minX) * (box.maxY - box.minY);
		};
	}

	private record FacePatch(
			Direction face,
			float minX,
			float maxX,
			float minY,
			float maxY,
			float minZ,
			float maxZ,
			float area) {

		int count() {
			return Math.clamp(Math.round(area * FACE_PARTICLES_PER_BLOCK), 1, MAX_PARTICLES_PER_FACE);
		}
	}

	private record Sample(float x, float y, float z, float sizeScale) {
	}

	private static boolean isVisible(long phase, int dx, int dz) {
		if (phase < HOLD_END_MS) {
			return phase >= chargeStart(dx, dz) + CHARGE_MS;
		}
		return phase < hideStart(dx, dz);
	}

	/**
	 * The wave starts at the upper-left cell of the volume and reaches the opposite corner, so cells closer to the
	 * upper-left cell appear first.
	 */
	private static long chargeStart(int dx, int dz) {
		return (long) (distance(dx, dz) * (SPREAD_MS - CHARGE_MS)) + jitter(dx, dz);
	}

	/**
	 * The field is wiped away in the order it appeared in, so the cells nearest to the opposite corner disappear first.
	 */
	private static long hideStart(int dx, int dz) {
		return HOLD_END_MS + (long) ((1.0F - distance(dx, dz)) * (RETRACT_MS - JITTER_MS)) + jitter(dx, dz);
	}

	/**
	 * Normalized distance from the cell at the upper-left corner of the volume, which is where the wave starts. With
	 * the rotation the volume is drawn with, its x axis points right on screen and its z axis points towards the lower
	 * right, so the cell {@code (0, 0)} is the upper-left one.
	 */
	private static float distance(int dx, int dz) {
		int ox = dx + MARGIN;
		int oz = dz + MARGIN;
		return Math.min(1.0F, Mth.sqrt(ox * ox + oz * oz) / MAX_DISTANCE);
	}

	private static long jitter(int dx, int dz) {
		int hash = dx * 73856093 ^ dz * 19349663;
		hash ^= hash >>> 13;
		return Math.floorMod(hash, (int) JITTER_MS + 1);
	}
}
