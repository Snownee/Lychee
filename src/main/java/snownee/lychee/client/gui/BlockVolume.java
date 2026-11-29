package snownee.lychee.client.gui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A rectangular volume of blocks drawn as a single GUI element by
 * {@link snownee.lychee.client.pip.VoxelElementRenderer}, so a group of blocks costs one offscreen texture and one
 * render pass instead of one pass per block.
 * <p>
 * Block coordinates span {@code [0, size)} on every axis. The pivot is the point of the volume, in block coordinates,
 * that is placed at the center of the element and used as the center of the isometric rotation.
 * <p>
 * Configure the volume before creating the element: {@link GuiGameElement#of(BlockVolume)} reads the size and pivot
 * immediately to compute the projected bounds. The block content may be updated afterwards, so an animated element can
 * keep one volume instead of rebuilding it every frame.
 * <p>
 * Besides blocks, the volume carries camera-facing {@link Particle sprites} that the element renderer draws into the
 * same texture, in 3D and with depth, so they stay part of the volume instead of being overlaid by the GUI.
 */
public final class BlockVolume {
	private final int sizeX;
	private final int sizeY;
	private final int sizeZ;
	private final List<BlockState> blocks;
	private final List<Particle> particles = new ArrayList<>();
	private float pivotX;
	private float pivotY;
	private float pivotZ;

	public BlockVolume(int sizeX, int sizeY, int sizeZ) {
		this.sizeX = sizeX;
		this.sizeY = sizeY;
		this.sizeZ = sizeZ;
		blocks = new ArrayList<>(Collections.nCopies(sizeX * sizeY * sizeZ, Blocks.AIR.defaultBlockState()));
		pivot(sizeX / 2F, sizeY / 2F, sizeZ / 2F);
	}

	public BlockVolume fill(BlockState blockState) {
		Collections.fill(blocks, blockState);
		return this;
	}

	public BlockVolume set(int x, int y, int z, BlockState blockState) {
		blocks.set(index(x, y, z), blockState);
		return this;
	}

	public BlockVolume pivot(float x, float y, float z) {
		pivotX = x;
		pivotY = y;
		pivotZ = z;
		return this;
	}

	public BlockState get(int x, int y, int z) {
		return blocks.get(index(x, y, z));
	}

	public int index(int x, int y, int z) {
		return x + sizeX * (y + sizeY * z);
	}

	public int sizeX() {
		return sizeX;
	}

	public int sizeY() {
		return sizeY;
	}

	public int sizeZ() {
		return sizeZ;
	}

	public float pivotX() {
		return pivotX;
	}

	public float pivotY() {
		return pivotY;
	}

	public float pivotZ() {
		return pivotZ;
	}

	public List<BlockState> blocks() {
		return blocks;
	}

	/**
	 * The sprite quads drawn inside the volume texture, in block coordinates. The list is mutable and may be cleared
	 * and refilled by the owner of the volume while the element stays alive.
	 */
	public List<Particle> particles() {
		return particles;
	}

	/**
	 * A sprite drawn as a camera-facing quad at {@code (x, y, z)} in block coordinates, with {@code size} in blocks.
	 * The color is multiplied into the sprite, so its alpha fades the sprite out.
	 */
	public record Particle(float x, float y, float z, float size, int color, TextureAtlasSprite sprite) {
	}
}
