package snownee.lychee.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.SculkSpreader;
import net.minecraft.world.level.block.SculkSpreader.ChargeCursor;
import net.minecraft.world.level.block.SculkVeinBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Runs {@code lychee:sculk_spreading} through the entry point the level sculk spreader uses. A sculk vein facing
 * down sits on the fixture block, so one charge use has to match and replace it.
 */
public final class SculkSpreadingTests {
	private static final BlockPos VEIN_POS = new BlockPos(2, 1, 2);
	private static final BlockPos SUPPORT_POS = VEIN_POS.below();

	@GameTest(maxTicks = 20)
	public void sculkSpreadingRunsRecipe(GameTestHelper helper) {
		helper.setBlock(SUPPORT_POS, Blocks.DIAMOND_BLOCK);
		BlockState vein = Blocks.SCULK_VEIN.defaultBlockState()
				.setValue(MultifaceBlock.getFaceProperty(Direction.DOWN), true);
		helper.setBlock(VEIN_POS, vein);
		SculkSpreader spreader = SculkSpreader.createLevelSpreader();
		ChargeCursor cursor = new ChargeCursor(helper.absolutePos(VEIN_POS), 10);
		((SculkVeinBlock) Blocks.SCULK_VEIN).attemptUseCharge(
				cursor,
				helper.getLevel(),
				helper.absolutePos(SUPPORT_POS),
				helper.getLevel().getRandom(),
				spreader,
				true
		);
		helper.assertBlockPresent(Blocks.GOLD_BLOCK, SUPPORT_POS);
		helper.succeed();
	}
}
