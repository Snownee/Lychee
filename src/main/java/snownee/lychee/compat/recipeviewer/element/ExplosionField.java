package snownee.lychee.compat.recipeviewer.element;

import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The explosion of the exploding categories, rebuilt after the vanilla explosion particles instead of a hand-made
 * timeline:
 * <ul>
 *     <li>{@code EXPLOSION_EMITTER} spawns six {@code EXPLOSION} sprites every tick for eight ticks at random offsets
 *     around the center, each of them living 6-9 ticks and cycling the 16-frame explosion sprite.</li>
 *     <li>The destroyed blocks add {@code POOF} and {@code SMOKE} puffs that fly out of the center with a random
 *     direction and speed, rise with the negative gravity of the vanilla particles and use the {@code generic}
 *     sprite frames.</li>
 * </ul>
 * The offsets, sizes and speeds are scaled down so the whole effect fits the five-block volume of the reader. The
 * volume is far bigger than the recipe card, so the part of the cloud that leaves the card is clipped away by the
 * recipe widget that draws the element.
 */
public final class ExplosionField extends ParticleField {
	private static final int EMIT_TICKS = 8;
	private static final int EMIT_PER_TICK = 6;
	private static final float EMIT_SPREAD = 1.2F;
	private static final float EMIT_SPREAD_Y = 0.9F;
	private static final float EXPLOSION_SIZE_SCALE = 1.0F;
	private static final int DEBRIS_COUNT = 12;
	private static final float DEBRIS_RADIUS = 1.6F;
	private static final float DEBRIS_SPEED = 0.02F;
	private static final float POOF_CHANCE = 1F / 3F;
	private static final Identifier[] EXPLOSION_SPRITES = ParticleSprites.frames("explosion", 16);
	private static final Identifier[] GENERIC_SPRITES = ParticleSprites.reversedFrames("generic", 8);
	private static final BlockState AIR = Blocks.AIR.defaultBlockState();

	private final int cycleTicks;
	private BlockState block = AIR;

	public ExplosionField(int cycleTicks) {
		this.cycleTicks = cycleTicks;
	}

	public long phase(long gameTime) {
		return Math.floorMod(gameTime, cycleTicks);
	}

	/**
	 * Writes the block into the middle cell. Only a changed block is written, so the content key of the element stays
	 * stable while the block sits still.
	 */
	public void setBlock(BlockState blockState) {
		if (blockState != block) {
			block = blockState;
			volume.set(BLOCK_CELL, BLOCK_CELL, BLOCK_CELL, blockState);
		}
	}

	@Override
	protected void onTick(long gameTime) {
		long phase = phase(gameTime);
		if (phase < EMIT_TICKS) {
			for (int i = 0; i < EMIT_PER_TICK; i++) {
				spawnExplosion(phase);
			}
		}
		if (phase == 0) {
			spawnDebris();
		}
	}

	private void spawnExplosion(long phase) {
		double x = CENTER + (random.nextDouble() - random.nextDouble()) * EMIT_SPREAD;
		double y = CENTER + (random.nextDouble() - random.nextDouble()) * EMIT_SPREAD_Y;
		double z = CENTER + (random.nextDouble() - random.nextDouble()) * EMIT_SPREAD;
		int lifetime = 6 + random.nextInt(4);
		float size = 2.0F * (1.0F - phase / (float) EMIT_TICKS * 0.5F) * EXPLOSION_SIZE_SCALE;
		float gray = 0.4F + random.nextFloat() * 0.6F;
		spawn(new SimParticle(EXPLOSION_SPRITES)
				.at(x, y, z)
				.life(lifetime)
				.size(size)
				.color(gray, gray, gray)
				.still());
	}

	private void spawnDebris() {
		for (int i = 0; i < DEBRIS_COUNT; i++) {
			Vec3 direction = randomDirection();
			float radius = (float) Math.cbrt(random.nextFloat()) * DEBRIS_RADIUS;
			double x = CENTER + direction.x * radius;
			double y = CENTER + direction.y * radius * 0.8;
			double z = CENTER + direction.z * radius;
			// vanilla: 0.5 / (radius / explosionRadius + 0.1) * random^2 + 0.3
			float speed = (0.5F / (radius / DEBRIS_RADIUS + 0.1F) * random.nextFloat() * random.nextFloat() + 0.3F)
					* DEBRIS_SPEED;
			if (random.nextFloat() < POOF_CHANCE) {
				spawnPoof(x, y, z, direction, speed);
			} else {
				spawnSmoke(x, y, z, direction, speed);
			}
		}
	}

	private void spawnPoof(double x, double y, double z, Vec3 direction, float speed) {
		int lifetime = Math.min(40, 2 + (int) (16.0F / (random.nextFloat() * 0.8F + 0.2F)));
		float size = 0.15F * (random.nextFloat() * random.nextFloat() * 6.0F + 1.0F);
		float gray = 0.7F + random.nextFloat() * 0.3F;
		spawn(new SimParticle(GENERIC_SPRITES)
				.at(x, y, z)
				.velocity(direction.x * speed, direction.y * speed, direction.z * speed)
				.rise()
				.friction(0.9F)
				.life(lifetime)
				.size(size)
				.color(gray, gray, gray));
	}

	private void spawnSmoke(double x, double y, double z, Vec3 direction, float speed) {
		int lifetime = Math.min(60, (int) (8.0F / (random.nextFloat() * 0.8F + 0.2F) * 2.5F));
		float size = 0.2F * (random.nextFloat() * 0.5F + 0.5F) * 2.0F * 0.75F * 2.5F;
		float gray = random.nextFloat() * 0.3F;
		spawn(new SimParticle(GENERIC_SPRITES)
				.at(x, y, z)
				.velocity(direction.x * speed, direction.y * speed, direction.z * speed)
				.rise()
				.friction(0.96F)
				.life(lifetime)
				.size(size)
				.growFast()
				.color(gray, gray, gray));
	}

	private Vec3 randomDirection() {
		double x = random.nextFloat() * 2.0F - 1.0F;
		double y = random.nextFloat() * 2.0F - 1.0F;
		double z = random.nextFloat() * 2.0F - 1.0F;
		double length = Math.sqrt(x * x + y * y + z * z);
		if (length < Mth.EPSILON) {
			return new Vec3(0, 1, 0);
		}
		return new Vec3(x / length, y / length, z / length);
	}
}
