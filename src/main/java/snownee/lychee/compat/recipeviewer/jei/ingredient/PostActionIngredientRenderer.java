package snownee.lychee.compat.recipeviewer.jei.ingredient;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.ingredients.IIngredientRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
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
			BlockPos.ZERO);

	@SuppressWarnings("removal")
	@Override
	public List<Component> getTooltip(PostAction ingredient, TooltipFlag tooltipFlag) {
		return getTooltipList(ingredient, Minecraft.getInstance().player);
	}

	@Override
	public void getTooltip(
			ITooltipBuilder tooltip,
			PostAction ingredient,
			Item.TooltipContext tooltipContext,
			@Nullable Player player,
			TooltipFlag tooltipFlag) {
		tooltip.addAll(getTooltipList(ingredient, player));
	}

	private static List<Component> getTooltipList(PostAction ingredient, @Nullable Player player) {
		if (ingredient == INGREDIENT_HACK_DUMMY) {
			return List.of();
		}
		return ActionRenderer.of(ingredient).getTooltips(ingredient, player);
	}

	@SuppressWarnings("removal")
	@Override
	public void render(GuiGraphics graphics, PostAction action) {
		if (action == INGREDIENT_HACK_DUMMY) {
			return;
		}
		ActionRenderer.of(action).internalRender(action, graphics, 0, 0);
	}
}