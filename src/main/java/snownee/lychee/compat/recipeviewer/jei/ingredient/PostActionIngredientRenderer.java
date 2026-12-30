package snownee.lychee.compat.recipeviewer.jei.ingredient;

import java.util.List;

import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.ingredients.IIngredientRenderer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import org.jspecify.annotations.Nullable;
import snownee.lychee.action.PlaceBlock;
import snownee.lychee.util.action.ActionRenderer;
import snownee.lychee.util.action.PostAction;
import snownee.lychee.util.action.PostActionCommonProperties;
import snownee.lychee.util.predicates.BlockPredicateExtensions;


public enum PostActionIngredientRenderer implements IIngredientRenderer<PostAction> {

	INSTANCE;

	public static final PostAction INGREDIENT_HACK_DUMMY = new PlaceBlock(
			PostActionCommonProperties.EMPTY,
			BlockPredicateExtensions.ANY,
			BlockPos.ZERO,
			false);

	@Override
	public void render(GuiGraphicsExtractor graphics, PostAction action) {
		if (action == INGREDIENT_HACK_DUMMY) {
			return;
		}
		ActionRenderer.of(action).internalRender(action, graphics, 0, 0);
	}

	@Override
	public List<Component> getTooltip(PostAction ingredient, Item.TooltipContext tooltipContext, @Nullable Player player, TooltipFlag tooltipFlag) {
		return List.of();
	}

	@Override
	public void getTooltip(ITooltipBuilder tooltip, PostAction ingredient, Item.TooltipContext tooltipContext, @Nullable Player player, TooltipFlag tooltipFlag) {
		if (ingredient == INGREDIENT_HACK_DUMMY) {
			return;
		}
		tooltip.addAll(ActionRenderer.of(ingredient).getTooltips(ingredient, player));
	}
}
