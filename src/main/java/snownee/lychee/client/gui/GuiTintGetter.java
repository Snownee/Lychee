package snownee.lychee.client.gui;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.DryFoliageColor;
import net.minecraft.world.level.FoliageColor;
import net.minecraft.world.level.GrassColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/**
 * The level of a block drawn in a GUI: no blocks and no light, but every biome tint resolves to the default color of the
 * vanilla palette. Contrary to the "in hand" palette used by block displays, where water is white, it colors water blue,
 * so the water of a cauldron is not drawn white.
 */
public final class GuiTintGetter implements BlockAndTintGetter {
	public static final BlockAndTintGetter INSTANCE = new GuiTintGetter();
	/**
	 * The water color of the plains biome, which is the vanilla default. The alpha channel must be opaque: a tint is used
	 * as the vertex color of the quads, so an alpha-less color would make the water transparent instead of blue.
	 */
	private static final int WATER_COLOR = ARGB.opaque(0x3F76E4);

	private GuiTintGetter() {
	}

	public static int getTint(ColorResolver color) {
		if (color == BiomeColors.GRASS_COLOR_RESOLVER) {
			return GrassColor.getDefaultColor();
		}
		if (color == BiomeColors.FOLIAGE_COLOR_RESOLVER) {
			return FoliageColor.FOLIAGE_DEFAULT;
		}
		if (color == BiomeColors.DRY_FOLIAGE_COLOR_RESOLVER) {
			return DryFoliageColor.FOLIAGE_DRY_DEFAULT;
		}
		if (color == BiomeColors.WATER_COLOR_RESOLVER) {
			return WATER_COLOR;
		}
		return -1;
	}

	@Override
	public int getBlockTint(BlockPos pos, ColorResolver color) {
		return getTint(color);
	}

	@Override
	public CardinalLighting cardinalLighting() {
		return CardinalLighting.DEFAULT;
	}

	@Override
	public LevelLightEngine getLightEngine() {
		return LevelLightEngine.EMPTY;
	}

	@Override
	public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
		return null;
	}

	@Override
	public BlockState getBlockState(BlockPos pos) {
		return Blocks.AIR.defaultBlockState();
	}

	@Override
	public FluidState getFluidState(BlockPos pos) {
		return Fluids.EMPTY.defaultFluidState();
	}

	@Override
	public int getHeight() {
		return 0;
	}

	@Override
	public int getMinY() {
		return 0;
	}
}
