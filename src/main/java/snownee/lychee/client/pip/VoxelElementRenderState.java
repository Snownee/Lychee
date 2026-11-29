package snownee.lychee.client.pip;

import org.joml.Matrix3x2f;
import org.jspecify.annotations.Nullable;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.util.Mth;
import snownee.lychee.client.gui.BlockVolume;

/**
 * A {@link BlockVolume} drawn by {@link VoxelElementRenderer} into a single offscreen texture.
 *
 * @param offsetX translation from the volume pivot to the texture center, in blocks, applied before the rotation
 * @param offsetY translation from the volume pivot to the texture center, in blocks, applied before the rotation
 * @param offsetZ translation from the volume pivot to the texture center, in blocks, applied before the rotation
 * @param scale   GUI pixels per block
 * @param x       left edge of the texture in GUI coordinates
 * @param y       top edge of the texture in GUI coordinates
 * @param w       width of the texture in GUI pixels
 * @param h       height of the texture in GUI pixels
 * @param scissorArea inherited scissor of the recipe widget
 * @param bounds  bounds used for GUI layer ordering
 */
public record VoxelElementRenderState(
		BlockVolume volume,
		float offsetX,
		float offsetY,
		float offsetZ,
		float scale,
		float x,
		float y,
		float w,
		float h,
		@Nullable ScreenRectangle scissorArea,
		@Nullable ScreenRectangle bounds) implements PictureInPictureRenderState {

	public VoxelElementRenderState(
			BlockVolume volume,
			float offsetX,
			float offsetY,
			float offsetZ,
			float scale,
			float x,
			float y,
			float w,
			float h,
			@Nullable ScreenRectangle scissorArea) {
		this(
				volume,
				offsetX,
				offsetY,
				offsetZ,
				scale,
				x,
				y,
				w,
				h,
				scissorArea,
				PictureInPictureRenderState.getBounds(x0(x), y0(y), x0(x) + extent(w), y0(y) + extent(h), scissorArea));
	}

	@Override
	public int x0() {
		return x0(x);
	}

	@Override
	public int y0() {
		return y0(y);
	}

	@Override
	public int x1() {
		return x0(x) + extent(w);
	}

	@Override
	public int y1() {
		return y0(y) + extent(h);
	}

	@Override
	public Matrix3x2f pose() {
		return new Matrix3x2f().translate(x - x0(x), y - y0(y));
	}

	private static int x0(float value) {
		return Mth.floor(value);
	}

	private static int y0(float value) {
		return Mth.floor(value);
	}

	private static int extent(float value) {
		return Math.max(1, Math.round(value));
	}
}
