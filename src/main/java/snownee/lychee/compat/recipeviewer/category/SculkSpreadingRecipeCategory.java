package snownee.lychee.compat.recipeviewer.category;

import org.joml.Vector2f;
import org.joml.Vector2fc;

import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import snownee.lychee.RecipeTypes;
import snownee.lychee.client.gui.AllGuiTextures;
import snownee.lychee.client.gui.GuiGameElement;
import snownee.lychee.client.gui.InteractiveRenderElement;
import snownee.lychee.client.gui.RenderElement;
import snownee.lychee.compat.recipeviewer.RvHelper;
import snownee.lychee.compat.recipeviewer.element.SculkVeinField;
import snownee.lychee.recipes.SculkSpreadingRecipe;
import snownee.lychee.util.VectorExtensions;
import snownee.lychee.util.predicates.BlockPredicateExtensions;

public class SculkSpreadingRecipeCategory extends ItemAndBlockCategory<SculkSpreadingRecipe> {
	public static final Vector2fc INPUT_BLOCK_POSITION = new Vector2f(37, 33);
	public static final Vector2fc METHOD_POSITION = new Vector2f(30, 10);
	public static final Vector2fc INFO_POSITION = VectorExtensions.offset(METHOD_POSITION, METHOD_SIZE, 4);
	private static final RenderElement QUESTION_MARK = RenderElement.create(AllGuiTextures.QUESTION_MARK).at(2, 2);

	public SculkSpreadingRecipeCategory() {
		super(RecipeTypes.SCULK_SPREADING);
		// the sculk vein field is drawn as an about 83 px wide volume, so the outputs need to sit further right than
		// in a regular item and block category, which only has to fit a 14 px input block
		width = 140;
		height = 72;
	}

	@Override
	public Vector2fc inputBlockPosition() {
		return INPUT_BLOCK_POSITION;
	}

	@Override
	public Vector2fc methodPosition() {
		return METHOD_POSITION;
	}

	@Override
	public Vector2fc infoPosition(SculkSpreadingRecipe recipe) {
		return INFO_POSITION;
	}

	@Override
	public void configureLayout(
			RvCategoryLayoutBuilder<SculkSpreadingRecipe> builder,
			RecipeHolder<SculkSpreadingRecipe> recipeHolder) {
		var recipe = recipeHolder.value();
		builder.ingredientGroup(recipe, new Vector2f(inputIngredientX(), builder.height() / 2F));
		builder.actionGroup(recipe, new Vector2f(builder.width() - 29, builder.height() / 2F - 2));
	}

	/**
	 * The input block is not drawn on its own: it sits in the middle of the sculk vein field, and the two are drawn
	 * together as one multi-block element, which keeps the block aligned with the field. The field is its own ground,
	 * so the input block does not get a shadow.
	 * <p>
	 * The field and its volume element are built once per recipe widget: only the volume content is updated per frame.
	 */
	@Override
	protected InteractiveRenderElement getInputBlockElement(
			SculkSpreadingRecipe recipe,
			Vector2fc inputBlockPosition,
			RvHelper helper) {
		SculkVeinField field = new SculkVeinField();
		// only reads the size and pivot of the volume, so the projection math is done once and the content can change
		GuiGameElement.GuiRenderBuilder volumeElement = GuiGameElement.of(field.volume())
				.scale(SculkVeinField.SCALE)
				.withSize(BLOCK_SIZE);
		InteractiveRenderElement element = RenderElement.create(graphics -> {
			BlockState blockState = getRenderingBlock(recipe);
			if (blockState.isAir()) {
				QUESTION_MARK.render(graphics);
				return;
			}
			long time = System.currentTimeMillis();
			field.update(blockState, time);
			volumeElement.render(graphics);
		});
		if (shouldRenderInputBlockTooltip(recipe)) {
			element.onTooltip(() -> BlockPredicateExtensions.getTooltips(
					getRenderingBlock(recipe),
					recipe.blockPredicate(),
					helper));
		}
		element.onInput(helper.inputOnBlock(() -> getRenderingBlock(recipe)));
		element.at(inputBlockPosition).withSize(BLOCK_SIZE).sortOrder(100);
		return element;
	}
}
