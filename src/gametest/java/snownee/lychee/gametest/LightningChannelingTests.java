package snownee.lychee.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Runs {@code lychee:lightning_channeling} through a real lightning bolt. The hook runs while the bolt collects
 * its hit entities, so the item only has to be near the strike.
 */
public final class LightningChannelingTests {
	private static final BlockPos ITEM_POS = new BlockPos(2, 1, 2);

	@GameTest(maxTicks = 60)
	public void lightningChannelingRunsRecipe(GameTestHelper helper) {
		helper.setBlock(ITEM_POS.below(), Blocks.STONE);
		helper.spawnItem(Items.COPPER_INGOT, Vec3.atCenterOf(ITEM_POS));
		Vec3 pos = helper.absoluteVec(Vec3.atCenterOf(ITEM_POS));
		LightningBolt bolt = new LightningBolt(EntityTypes.LIGHTNING_BOLT, helper.getLevel());
		bolt.setPos(pos.x, pos.y, pos.z);
		helper.getLevel().addFreshEntity(bolt);
		helper.succeedWhen(() -> helper.assertItemEntityPresent(Items.EMERALD, ITEM_POS, 4));
	}
}
