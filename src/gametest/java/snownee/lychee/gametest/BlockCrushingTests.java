package snownee.lychee.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * End-to-end run of {@code lychee:block_crushing}: a falling anvil lands on basalt next to an amethyst shard,
 * matches the fixture recipe, consumes the shard and drops gold nuggets.
 */
public final class BlockCrushingTests {
	private static final BlockPos LANDING = new BlockPos(2, 0, 2);
	private static final BlockPos LANDING_ABOVE = LANDING.above();

	@GameTest(maxTicks = 120)
	public void fallingAnvilCrushingRunsRecipe(GameTestHelper helper) {
		helper.setBlock(LANDING, Blocks.BASALT);
		helper.spawnItem(Items.AMETHYST_SHARD, Vec3.atCenterOf(LANDING_ABOVE));
		FallingBlockEntity.fall(
				helper.getLevel(),
				helper.absolutePos(LANDING.above(5)),
				Blocks.ANVIL.defaultBlockState()
		);
		helper.succeedWhen(() -> {
			helper.assertItemEntityPresent(Items.GOLD_NUGGET, LANDING_ABOVE, 2);
			helper.assertItemEntityNotPresent(Items.AMETHYST_SHARD, LANDING_ABOVE, 2);
		});
	}

	@GameTest(maxTicks = 120)
	public void wrongLandingBlockDoesNothing(GameTestHelper helper) {
		helper.setBlock(LANDING, Blocks.STONE);
		helper.spawnItem(Items.AMETHYST_SHARD, Vec3.atCenterOf(LANDING_ABOVE));
		FallingBlockEntity.fall(
				helper.getLevel(),
				helper.absolutePos(LANDING.above(5)),
				Blocks.ANVIL.defaultBlockState()
		);
		helper.startSequence()
				.thenIdle(60)
				.thenExecute(() -> {
					helper.assertItemEntityNotPresent(Items.GOLD_NUGGET, LANDING_ABOVE, 3);
					helper.assertItemEntityPresent(Items.AMETHYST_SHARD, LANDING_ABOVE, 3);
				})
				.thenSucceed();
	}
}
