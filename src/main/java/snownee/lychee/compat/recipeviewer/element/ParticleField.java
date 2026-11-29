package snownee.lychee.compat.recipeviewer.element;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.util.RandomSource;
import snownee.lychee.client.gui.BlockVolume;

/**
 * Base of the animated particle effects of the recipe viewer. Particles are simulated on game ticks, like the vanilla
 * particle engine, and the volume only receives an interpolated snapshot each frame. That keeps the generation and the
 * movement of the particles close to the game instead of hard-coding a timeline per effect.
 */
public abstract class ParticleField {
	public static final int SIZE = 5;
	public static final float CENTER = SIZE / 2F;
	/**
	 * The block cell whose center is the pivot of the volume.
	 */
	public static final int BLOCK_CELL = SIZE / 2;
	/**
	 * A frame that was not rendered for a long time (a page switch, a pause) must not replay hundreds of ticks.
	 */
	private static final long MAX_CATCH_UP_TICKS = 200L;
	protected final BlockVolume volume = new BlockVolume(SIZE, SIZE, SIZE).pivot(CENTER, CENTER, CENTER);
	protected final RandomSource random = RandomSource.create();
	private final List<SimParticle> particles = new ArrayList<>();
	private long lastTick = Long.MIN_VALUE;

	public final BlockVolume volume() {
		return volume;
	}

	/**
	 * Advances the simulation to the current game time and rewrites the particle snapshot of the volume.
	 */
	public final void update(long gameTime, float partialTick) {
		if (lastTick == Long.MIN_VALUE || gameTime < lastTick || gameTime - lastTick > MAX_CATCH_UP_TICKS) {
			lastTick = gameTime - 1;
			particles.clear();
		}
		while (lastTick < gameTime) {
			lastTick++;
			tickParticles();
			onTick(lastTick);
		}
		List<BlockVolume.Particle> output = volume.particles();
		output.clear();
		if (particles.isEmpty()) {
			return;
		}
		TextureAtlas atlas = ParticleSprites.atlas();
		for (SimParticle particle : particles) {
			output.add(particle.snapshot(atlas, partialTick));
		}
	}

	/**
	 * Called once per game tick after the existing particles moved, which is the order the vanilla particle engine
	 * uses for particles that spawn other particles, such as the explosion emitter.
	 */
	protected abstract void onTick(long gameTime);

	final void spawn(SimParticle particle) {
		particles.add(particle);
	}

	private void tickParticles() {
		particles.removeIf(particle -> !particle.tick());
	}
}
