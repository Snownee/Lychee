package snownee.lychee.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Runs {@code lychee:item_inside} through the real item entity tick hook (every 20 ticks). The item sits in a
 * water column so it stays inside the block while the counter reaches zero.
 */
public final class ItemInsideTests {
	private static final BlockPos ITEM_POS = new BlockPos(2, 1, 2);

	@GameTest(maxTicks = 60)
	public void itemInsideRunsRecipe(GameTestHelper helper) {
		helper.setBlock(ITEM_POS.below(), Blocks.STONE);
		for (int y = 0; y < 3; y++) {
			helper.setBlock(ITEM_POS.above(y), Blocks.WATER);
		}
		helper.spawnItem(Items.AMETHYST_SHARD, Vec3.atCenterOf(ITEM_POS));
		helper.succeedWhen(() -> helper.assertItemEntityPresent(Items.GOLD_NUGGET, ITEM_POS, 3));
	}
}
