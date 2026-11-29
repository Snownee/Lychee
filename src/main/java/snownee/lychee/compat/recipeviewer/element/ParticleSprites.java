package snownee.lychee.compat.recipeviewer.element;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;

/**
 * Looks up the sprites of the particle atlas for the animated elements of the recipe viewer. The atlas is asked every
 * time instead of caching sprites, so a resource reload cannot leave the elements with stale sprites.
 */
public final class ParticleSprites {
	private ParticleSprites() {
	}

	public static TextureAtlas atlas() {
		return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES);
	}

	public static Identifier id(String path) {
		return Identifier.withDefaultNamespace(path);
	}

	public static Identifier[] frames(String prefix, int count) {
		Identifier[] ids = new Identifier[count];
		for (int i = 0; i < count; i++) {
			ids[i] = id(prefix + "_" + i);
		}
		return ids;
	}

	/**
	 * The same as {@link #frames(String, int)}, but in reverse order, which is how the vanilla smoke particles run
	 * through the {@code generic} sprites.
	 */
	public static Identifier[] reversedFrames(String prefix, int count) {
		Identifier[] ids = new Identifier[count];
		for (int i = 0; i < count; i++) {
			ids[i] = id(prefix + "_" + (count - 1 - i));
		}
		return ids;
	}
}
