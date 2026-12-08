package snownee.lychee.compat.recipeviewer.element;

import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import snownee.lychee.client.gui.BlockVolume;

/**
 * One simulated particle of a {@link ParticleField}. The fields mirror the vanilla particle classes: the position is
 * integrated with gravity and friction on each game tick, the previous position is kept so the frame can interpolate,
 * and the sprite frame is picked from the age and lifetime the same way {@code SpriteSet#get(int, int)} does.
 */
final class SimParticle {
	private double prevX;
	private double prevY;
	private double prevZ;
	private double x;
	private double y;
	private double z;
	private double xd;
	private double yd;
	private double zd;
	private float gravity;
	private float friction = 0.98F;
	private boolean moves = true;
	private int age;
	private int lifetime = 10;
	private float size = 0.2F;
	private boolean growFast;
	private float red = 1;
	private float green = 1;
	private float blue = 1;
	private final Identifier[] sprites;

	SimParticle(Identifier[] sprites) {
		this.sprites = sprites;
	}

	SimParticle at(double x, double y, double z) {
		this.x = x;
		this.y = y;
		this.z = z;
		prevX = x;
		prevY = y;
		prevZ = z;
		return this;
	}

	SimParticle velocity(double xd, double yd, double zd) {
		this.xd = xd;
		this.yd = yd;
		this.zd = zd;
		return this;
	}

	/**
	 * Negative gravity, which makes smoke rise like the vanilla {@code BaseAshSmokeParticle}.
	 */
	SimParticle rise() {
		gravity = -0.1F;
		return this;
	}

	SimParticle friction(float friction) {
		this.friction = friction;
		return this;
	}

	SimParticle life(int lifetime) {
		this.lifetime = Math.max(1, lifetime);
		return this;
	}

	SimParticle size(float size) {
		this.size = size;
		return this;
	}

	/**
	 * Smoke grows over the first frames, like {@code BaseAshSmokeParticle#getQuadSize}.
	 */
	SimParticle growFast() {
		growFast = true;
		return this;
	}

	SimParticle color(float red, float green, float blue) {
		this.red = red;
		this.green = green;
		this.blue = blue;
		return this;
	}

	/**
	 * The explosion sprites do not move, they only cycle their frames, like {@code HugeExplosionParticle}.
	 */
	SimParticle still() {
		moves = false;
		return this;
	}

	/**
	 * @return {@code false} when the particle died and must be removed
	 */
	boolean tick() {
		prevX = x;
		prevY = y;
		prevZ = z;
		if (age >= lifetime) {
			return false;
		}
		age++;
		if (moves) {
			yd -= 0.04F * gravity;
			x += xd;
			y += yd;
			z += zd;
			xd *= friction;
			yd *= friction;
			zd *= friction;
		}
		return true;
	}

	BlockVolume.Particle snapshot(TextureAtlas atlas, float partialTick) {
		float quadSize = growFast ? size * Math.clamp((age + partialTick) / lifetime * 32F, 0F, 1F) : size;
		int frame = sprites.length == 1
				? 0
				: Math.min(sprites.length - 1, age * (sprites.length - 1) / lifetime);
		return new BlockVolume.Particle(
				(float) Mth.lerp(partialTick, prevX, x),
				(float) Mth.lerp(partialTick, prevY, y),
				(float) Mth.lerp(partialTick, prevZ, z),
				quadSize,
				ARGB.colorFromFloat(1F, red, green, blue),
				atlas.getSprite(sprites[frame]));
	}
}
