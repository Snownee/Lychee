package snownee.lychee.compat.recipeviewer.category;

import java.util.Objects;
import java.util.function.Function;

import org.joml.Vector2f;
import org.joml.Vector2fc;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import snownee.lychee.RecipeTypes;
import snownee.lychee.client.gui.GuiGameElement;
import snownee.lychee.client.gui.InteractiveRenderElement;
import snownee.lychee.client.gui.RenderElement;
import snownee.lychee.compat.recipeviewer.RvHelper;
import snownee.lychee.compat.recipeviewer.element.ExplosionField;
import snownee.lychee.compat.recipeviewer.element.InfoElementHelper;
import snownee.lychee.compat.recipeviewer.element.ShadowElement;
import snownee.lychee.recipes.BlockExplodingRecipe;
import snownee.lychee.util.VectorExtensions;
import snownee.lychee.util.predicates.BlockPredicateExtensions;


public class BlockExplodingRecipeCategory extends ItemAndBlockCategory<BlockExplodingRecipe> {
	public static final Vector2fc INPUT_BLOCK_POSITION = new Vector2f(22, 20);
	public static final Vector2fc INFO_POSITION = VectorExtensions.offset(INPUT_BLOCK_POSITION, -InfoElementHelper.INFO_SIZE - 4, 0);
	private static final int EXPLOSION_CYCLE_TICKS = 48;
	private static final int BLOCK_HIDE_TICKS = 16;
	private static final float EXPLOSION_SCALE = 15;
	private static final BlockState AIR = Blocks.AIR.defaultBlockState();
	private final ShadowElement shadowElement = new ShadowElement(BLOCK_SIZE, 36, 9);

	public BlockExplodingRecipeCategory() {
		super(RecipeTypes.BLOCK_EXPLODING);
	}

	@Override
	public void setupDecorations(DecorationMapBuilder<BlockExplodingRecipe> mapBuilder) {
		super.setupDecorations(mapBuilder);
		mapBuilder.put("method", RvCategoryDecoration.NOTHING);
	}

	@Override
	public Vector2fc inputBlockPosition() {
		return INPUT_BLOCK_POSITION;
	}

	@Override
	public Vector2fc infoPosition(BlockExplodingRecipe recipe) {
		return INFO_POSITION;
	}

	/**
	 * The input block is drawn as a block volume instead of a single block, which lets the explosion particles live in
	 * the same volume and be occluded by the block. The block is blown up periodically: it disappears for the emitter
	 * ticks at the start of the burst, then comes back while the smoke fades out.
	 */
	@Override
	protected InteractiveRenderElement getInputBlockElement(
			BlockExplodingRecipe recipe,
			Vector2fc inputBlockPosition,
			RvHelper helper) {
		ExplosionField field = new ExplosionField(EXPLOSION_CYCLE_TICKS);
		GuiGameElement.GuiRenderBuilder volumeElement = GuiGameElement.of(field.volume())
				.scale(EXPLOSION_SCALE)
				.withSize(BLOCK_SIZE);
		Function<BlockState, RenderElement> blockElement = blockState -> RenderElement.create(graphics -> {
			Minecraft minecraft = Minecraft.getInstance();
			long gameTime = Objects.requireNonNull(minecraft.level).getGameTime();
			float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaTicks();
			field.setBlock(field.phase(gameTime) < BLOCK_HIDE_TICKS ? AIR : blockState.rotate(Rotation.CLOCKWISE_180));
			field.update(gameTime, partialTick);
			volumeElement.render(graphics);
		});
		InteractiveRenderElement result = shadowElement.blockWithShadow(() -> getRenderingBlock(recipe), blockElement);
		if (shouldRenderInputBlockTooltip(recipe)) {
			result.onTooltip(() -> BlockPredicateExtensions.getTooltips(
					getRenderingBlock(recipe),
					recipe.blockPredicate(),
					helper));
		}
		return result.onInput(helper.inputOnBlock(() -> getRenderingBlock(recipe)))
				.at(inputBlockPosition)
				.withSize(BLOCK_SIZE);
	}
}
