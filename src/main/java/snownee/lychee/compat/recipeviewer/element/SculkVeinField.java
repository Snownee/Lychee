package snownee.lychee.compat.recipeviewer.element;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.Direction;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import snownee.lychee.client.gui.BlockVolume;

/**
 * Holds the animated sculk vein field of the sculk spreading category. The field creeps out of the cell at the upper
 * left corner of the volume, sweeps to the opposite corner, holds for a moment, is wiped away in the same order and
 * repeats. Every cell is announced by a sculk charge particle, and a sculk charge pop particle is drawn when it
 * appears.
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
		}
		updateParticles(phase);
	}

	/**
	 * Fills the particle sprites of the volume for this frame: a sculk charge rises out of its cell and drifts away
	 * from the middle of the field, and a sculk charge pop marks the cell right before its vein appears. The sprites
	 * are stored in the volume, so the element renderer draws them in 3D with the field instead of the GUI overlaying
	 * them as flat images.
	 */
	private void updateParticles(long phase) {
		List<BlockVolume.Particle> particles = volume.particles();
		particles.clear();
		if (phase >= HOLD_END_MS) {
			return;
		}
		TextureAtlas atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES);
		for (int dz = -MARGIN; dz <= MARGIN; dz++) {
			for (int dx = -MARGIN; dx <= MARGIN; dx++) {
				if (dx == 0 && dz == 0) {
					continue;
				}
				long chargeAge = phase - chargeStart(dx, dz);
				if (chargeAge >= 0 && chargeAge < CHARGE_MS) {
					particles.add(chargeParticle(atlas, dx, dz, chargeAge));
				}
				long popAge = chargeAge - CHARGE_MS;
				if (popAge >= 0 && popAge < POP_MS) {
					particles.add(popParticle(atlas, dx, dz, popAge));
				}
			}
		}
	}

	private static BlockVolume.Particle chargeParticle(TextureAtlas atlas, int dx, int dz, long age) {
		float progress = age / (float) CHARGE_MS;
		float drift = CHARGE_DRIFT * progress;
		float length = Mth.sqrt(dx * dx + dz * dz);
		int alpha = Math.round(255 * (1.0F - progress * progress));
		int frame = Math.min(CHARGE_SPRITES.length - 1, (int) (progress * CHARGE_SPRITES.length));
		return new BlockVolume.Particle(
				dx + PIVOT_X + dx / length * drift,
				1.0F + CHARGE_RISE * progress,
				dz + PIVOT_Z + dz / length * drift,
				CHARGE_SIZE,
				ARGB.white(alpha),
				atlas.getSprite(CHARGE_SPRITES[frame]));
	}

	private static BlockVolume.Particle popParticle(TextureAtlas atlas, int dx, int dz, long age) {
		float progress = age / (float) POP_MS;
		int alpha = Math.round(255 * (1.0F - progress));
		int frame = Math.min(POP_SPRITES.length - 1, (int) (progress * POP_SPRITES.length));
		return new BlockVolume.Particle(
				dx + PIVOT_X,
				1.0F,
				dz + PIVOT_Z,
				POP_SIZE + 0.3F * progress,
				ARGB.white(alpha),
				atlas.getSprite(POP_SPRITES[frame]));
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
