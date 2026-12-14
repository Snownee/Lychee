package snownee.lychee.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * End-to-end run of {@code lychee:item_burning}: a paper item dies while burning and the fixture's post action
 * drops a gold nugget. This exercises the {@code ItemEntity.hurtServer} hook, the recipe cache lookup, the
 * item input matching and the post action pipeline.
 */
public final class ItemBurningTests {
	private static final BlockPos ITEM_POS = new BlockPos(2, 1, 2);

	@GameTest(maxTicks = 40)
	public void burningRecipeDropsOutputAndConsumesInput(GameTestHelper helper) {
		helper.setBlock(ITEM_POS.below(), Blocks.STONE);
		ItemEntity item = helper.spawnItem(Items.PAPER, Vec3.atCenterOf(ITEM_POS));
		item.setRemainingFireTicks(200);
		helper.hurt(item, helper.getLevel().damageSources().generic(), 10);
		helper.succeedWhen(() -> {
			helper.assertItemEntityPresent(Items.GOLD_NUGGET, ITEM_POS, 2);
			helper.assertItemEntityNotPresent(Items.PAPER, ITEM_POS, 2);
		});
	}
}
