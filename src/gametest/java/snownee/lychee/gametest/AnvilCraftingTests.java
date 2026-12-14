package snownee.lychee.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Runs {@code lychee:anvil_crafting} through a real {@link AnvilMenu}: the mixin replaces vanilla's result once
 * both inputs are set and the menu recomputes.
 */
@SuppressWarnings("removal") // makeMockServerPlayerInLevel is the only helper returning an in-level ServerPlayer.
public final class AnvilCraftingTests {

	@GameTest(maxTicks = 20)
	public void anvilMenuShowsRecipeResult(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		AnvilMenu menu = new AnvilMenu(0, player.getInventory());
		menu.getSlot(AnvilMenu.INPUT_SLOT).set(new ItemStack(Items.STONE, 2));
		menu.getSlot(AnvilMenu.ADDITIONAL_SLOT).set(new ItemStack(Items.STONE, 1));
		menu.createResult();
		ItemStack result = menu.getSlot(AnvilMenu.RESULT_SLOT).getItem();
		helper.assertTrue(result.is(Items.EMERALD), "Expected the anvil recipe result, got " + result);
		helper.assertTrue(menu.getCost() > 0, "Expected a non-zero level cost");
		helper.succeed();
	}
}
