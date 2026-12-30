package snownee.lychee.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Runs {@code lychee:random_block_ticking} through the real {@code BlockState.randomTick} hook and checks that the
 * server's random-tick loop will actually consider the recipe block. Other tests guard against the recipe cache
 * making unrelated blocks randomly tickable.
 */
public final class RandomBlockTickingTests {
	private static final BlockPos FIXTURE_POS = new BlockPos(1, 0, 1);
	private static final BlockPos CONTROL_POS = new BlockPos(3, 0, 1);

	@GameTest(maxTicks = 20)
	public void placeActionRunsOnRandomTick(GameTestHelper helper) {
		helper.setBlock(FIXTURE_POS, Blocks.MOSS_BLOCK);
		randomTick(helper, FIXTURE_POS);
		helper.assertBlockPresent(Blocks.DIRT, FIXTURE_POS);
		helper.succeed();
	}

	@GameTest(maxTicks = 20)
	public void recipeBlockIsRandomlyTickable(GameTestHelper helper) {
		helper.setBlock(FIXTURE_POS, Blocks.MOSS_BLOCK);
		BlockPos absolute = helper.absolutePos(FIXTURE_POS);
		LevelChunk chunk = helper.getLevel().getChunkAt(absolute);
		var section = chunk.getSection(chunk.getSectionIndex(absolute.getY()));
		helper.assertTrue(
				Blocks.MOSS_BLOCK.defaultBlockState().isRandomlyTicking(),
				"Recipe block should be randomly tickable through Lychee");
		helper.assertTrue(
				section.isRandomlyTickingBlocks(),
				"Chunk section should count the recipe block as randomly ticking");
		helper.assertFalse(
				Blocks.DIORITE.defaultBlockState().isRandomlyTicking(),
				"Unrelated blocks should not be randomly tickable through Lychee");
		helper.succeed();
	}

	@GameTest(maxTicks = 20)
	public void otherBlocksAreNotRandomlyTicked(GameTestHelper helper) {
		helper.setBlock(CONTROL_POS, Blocks.DIORITE);
		randomTick(helper, CONTROL_POS);
		helper.assertBlockPresent(Blocks.DIORITE, CONTROL_POS);
		helper.succeed();
	}

	private static void randomTick(GameTestHelper helper, BlockPos pos) {
		var level = helper.getLevel();
		BlockPos absolute = helper.absolutePos(pos);
		level.getBlockState(absolute).randomTick(level, absolute, level.getRandom());
	}
}
