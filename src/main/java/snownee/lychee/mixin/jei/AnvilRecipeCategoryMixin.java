package snownee.lychee.mixin.jei;

import org.joml.Vector2f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.vanilla.IJeiAnvilRecipe;
import mezz.jei.library.plugins.vanilla.anvil.AnvilRecipeCategory;
import snownee.lychee.compat.recipeviewer.category.RvCategory;
import snownee.lychee.compat.recipeviewer.jei.display.AnvilCraftingDisplay;
import snownee.lychee.compat.recipeviewer.jei.element.RenderElementAdapter;

@Mixin(value = AnvilRecipeCategory.class, remap = false)
public class AnvilRecipeCategoryMixin {
	// The position cannot live in a mixin field initializer: JEI ships this category with a condensed constructor
	// that reuses local slot 0, and mixin writes field initializers into the constructor, where slot 0 no longer
	// holds "this" and the resulting putfield fails verification
	@Inject(method = "createRecipeExtras*", at = @At("TAIL"))
	private void onRecipeExtras(IRecipeExtrasBuilder builder, IJeiAnvilRecipe recipe, IFocusGroup focuses, CallbackInfo ci) {
		if (recipe instanceof AnvilCraftingDisplay display && RvCategory.needInfo(display.recipeHolder().value())) {
			builder.addWidget(new RenderElementAdapter(RvCategory.infoIcon(display.recipeHolder()).at(new Vector2f(83, 18))));
		}
	}
}
