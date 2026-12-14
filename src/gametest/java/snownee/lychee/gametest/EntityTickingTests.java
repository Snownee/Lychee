package snownee.lychee.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/**
 * Runs {@code lychee:entity_ticking} through the real entity tick hook. The fixture only matches pigs, which no
 * other test spawns.
 */
public final class EntityTickingTests {
	private static final BlockPos PIG_POS = new BlockPos(2, 1, 2);

	@GameTest(maxTicks = 60)
	public void entityTickingRunsRecipe(GameTestHelper helper) {
		helper.setBlock(PIG_POS.below(), Blocks.STONE);
		helper.spawnWithNoFreeWill(EntityTypes.PIG, PIG_POS);
		helper.succeedWhen(() -> helper.assertItemEntityPresent(Items.GOLD_NUGGET, PIG_POS, 3));
	}
}
