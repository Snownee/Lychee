package snownee.lychee.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Interaction recipes are normally driven by the client. Both tests go through the server side entry points
 * that Lychee hooks, with a vanilla mock server player instead of a real client.
 */
@SuppressWarnings("removal") // makeMockServerPlayerInLevel is the only helper returning an in-level ServerPlayer.
public final class InteractionTests {
	private static final BlockPos INTERACTING_POS = new BlockPos(1, 0, 2);
	private static final BlockPos CLICKING_POS = new BlockPos(4, 0, 2);

	@GameTest(maxTicks = 20)
	public void blockInteractingRunsRecipe(GameTestHelper helper) {
		helper.setBlock(INTERACTING_POS, Blocks.NOTE_BLOCK);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos absolute = helper.absolutePos(INTERACTING_POS);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false);
		player.gameMode.useItemOn(player, helper.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
		helper.succeedWhen(() -> helper.assertItemEntityPresent(Items.GOLD_NUGGET, INTERACTING_POS, 2));
	}

	@GameTest(maxTicks = 20)
	public void blockClickingAbortRunsRecipe(GameTestHelper helper) {
		helper.setBlock(CLICKING_POS, Blocks.NOTE_BLOCK);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.gameMode.handleBlockBreakAction(
				helper.absolutePos(CLICKING_POS),
				ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK,
				Direction.UP,
				helper.getLevel().getHeight(),
				0
		);
		helper.succeedWhen(() -> helper.assertItemEntityPresent(Items.GOLD_NUGGET, CLICKING_POS, 2));
	}

	// The fixture has no block_in: Fabric fires PlayerBlockBreakEvents.AFTER after vanilla removed the block, and
	// BlockClickingRecipe looks the block up from the level at that point.
	@GameTest(maxTicks = 20)
	public void blockClickingStopRunsRecipe(GameTestHelper helper) {
		helper.setBlock(CLICKING_POS, Blocks.NOTE_BLOCK);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.gameMode.destroyBlock(helper.absolutePos(CLICKING_POS));
		helper.succeedWhen(() -> helper.assertItemEntityPresent(Items.EMERALD, CLICKING_POS, 2));
	}
}
