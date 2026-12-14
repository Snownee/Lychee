package snownee.lychee.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import snownee.lychee.RecipeTypes;
import snownee.lychee.util.recipe.LycheeRecipeType;

/**
 * Datapack contract test: loads one fixture recipe per recipe type, which catches codec and registration
 * regressions for types that have no behavioural test yet.
 */
public final class RecipeLoadingTests {

	@GameTest(maxTicks = 20)
	public void everyRecipeTypeHasItsFixture(GameTestHelper helper) {
		for (LycheeRecipeType<?> type : RecipeTypes.ALL) {
			GameTestSupport.assertFixtureLoaded(helper, type);
		}
		helper.succeed();
	}
}
