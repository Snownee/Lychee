package snownee.lychee.compat.recipeviewer.element;

import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The electric sparks around the lightning rod, copied from the vanilla behavior:
 * <ul>
 *     <li>{@code LightningRodBlock#animateTick} spawns {@code ELECTRIC_SPARK} along the axis of the rod, within half a
 *     block of the block center and 0.125 blocks away from the axis, with a velocity of up to 0.25 blocks per tick
 *     along the axis.</li>
 *     <li>The spark itself is a {@code GlowParticle}: a tiny (0.075-0.15 blocks) glow sprite tinted pinkish white,
 *     living only 2-3 ticks.</li>
 * </ul>
 * The vanilla rod only does that rarely while it is thundering; the reader plays a small burst of them in every strike
 * window so the effect can be seen at all.
 */
public final class LightningSparkField extends ParticleField {
	public static final int CYCLE_TICKS = 80;
	public static final int STRIKE_TICKS = 8;
	private static final int SPARKS_PER_TICK = 4;
	private static final float AXIS_RADIUS = 0.125F;
	private static final float AXIS_HALF_LENGTH = 0.5F;
	private static final float SPARK_SPEED = 0.25F;
	private static final Identifier GLOW = ParticleSprites.id("glow");
	private static final Identifier[] GLOW_SPRITES = {GLOW};
	private static final BlockState ROD = Blocks.LIGHTNING_ROD.weathering().unaffected().defaultBlockState();
	private static final BlockState AIR = Blocks.AIR.defaultBlockState();

	private BlockState rod = AIR;

	public void setRodPowered(boolean powered) {
		BlockState blockState = ROD.setValue(LightningRodBlock.POWERED, powered);
		if (blockState != rod) {
			rod = blockState;
			volume.set(BLOCK_CELL, BLOCK_CELL, BLOCK_CELL, blockState);
		}
	}

	private long phase(long gameTime) {
		return Math.floorMod(gameTime, CYCLE_TICKS);
	}

	@Override
	protected void onTick(long gameTime) {
		if (phase(gameTime) >= STRIKE_TICKS) {
			return;
		}
		for (int i = 0; i < SPARKS_PER_TICK; i++) {
			double x = CENTER + (random.nextDouble() * 2.0 - 1.0) * AXIS_RADIUS;
			double y = CENTER + (random.nextDouble() * 2.0 - 1.0) * AXIS_HALF_LENGTH;
			double z = CENTER + (random.nextDouble() * 2.0 - 1.0) * AXIS_RADIUS;
			double yd = (random.nextDouble() * 2.0 - 1.0) * SPARK_SPEED;
			spawn(new SimParticle(GLOW_SPRITES)
					.at(x, y, z)
					.velocity(0, yd, 0)
					.friction(0.96F)
					.life(2 + random.nextInt(2))
					.size(0.25F + random.nextFloat() * 0.2F)
					.color(1.0F, 0.9F, 1.0F));
		}
	}
}
