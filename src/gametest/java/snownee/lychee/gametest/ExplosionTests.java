package snownee.lychee.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Runs {@code lychee:item_exploding} and {@code lychee:block_exploding} through a real server explosion.
 */
public final class ExplosionTests {
	private static final BlockPos CENTER = new BlockPos(2, 1, 2);

	@GameTest(maxTicks = 60)
	public void itemExplodingRunsRecipe(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.STONE);
		helper.spawnItem(Items.COAL, Vec3.atCenterOf(CENTER));
		explode(helper, CENTER);
		helper.succeedWhen(() -> helper.assertItemEntityPresent(Items.DIAMOND, CENTER, 4));
	}

	@GameTest(maxTicks = 60)
	public void blockExplodingRunsRecipe(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.REDSTONE_BLOCK);
		explode(helper, CENTER.below());
		helper.succeedWhen(() -> helper.assertItemEntityPresent(Items.EMERALD, CENTER.below(), 4));
	}

	private static void explode(GameTestHelper helper, BlockPos pos) {
		Vec3 center = Vec3.atCenterOf(helper.absolutePos(pos));
		helper.getLevel().explode(null, center.x, center.y, center.z, 2.0F, Level.ExplosionInteraction.BLOCK);
	}
}
