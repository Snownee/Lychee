package snownee.lychee.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * In-game tests for the post action system. Each fixture contains one recipe with a focused action sequence, and
 * every test triggers it through a real {@code ServerPlayerGameMode.useItemOn} call on a mock server player.
 */
@SuppressWarnings("removal") // makeMockServerPlayerInLevel is the only helper returning an in-level ServerPlayer.
public final class PostActionTests {
	private static final BlockPos POS = new BlockPos(2, 0, 2);

	@GameTest(maxTicks = 20)
	public void ifActionTakesThenBranch(GameTestHelper helper) {
		helper.setBlock(POS, Blocks.OAK_LOG);
		useItemOn(helper, POS, Direction.UP, ItemStack.EMPTY);
		helper.assertItemEntityPresent(Items.DIAMOND, POS, 2);
		helper.assertItemEntityNotPresent(Items.COAL, POS, 2);
		helper.succeed();
	}

	@GameTest(maxTicks = 20)
	public void ifActionTakesElseBranch(GameTestHelper helper) {
		helper.setBlock(POS, Blocks.OAK_LOG);
		useItemOn(helper, POS, Direction.DOWN, ItemStack.EMPTY);
		helper.assertItemEntityPresent(Items.COAL, POS, 2);
		helper.assertItemEntityNotPresent(Items.DIAMOND, POS, 2);
		helper.succeed();
	}

	@GameTest(maxTicks = 20)
	public void exitStopsRemainingActions(GameTestHelper helper) {
		helper.setBlock(POS, Blocks.SPRUCE_LOG);
		useItemOn(helper, POS, Direction.UP, ItemStack.EMPTY);
		helper.assertItemEntityPresent(Items.SUGAR, POS, 2);
		helper.assertItemEntityNotPresent(Items.EMERALD, POS, 2);
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void delayDefersFollowingActions(GameTestHelper helper) {
		helper.setBlock(POS, Blocks.JUNGLE_LOG);
		useItemOn(helper, POS, Direction.UP, ItemStack.EMPTY);
		helper.assertItemEntityNotPresent(Items.DIAMOND, POS, 2);
		helper.succeedWhen(() -> helper.assertItemEntityPresent(Items.DIAMOND, POS, 2));
	}

	@GameTest(maxTicks = 20)
	public void randomActionRepeatsChildren(GameTestHelper helper) {
		helper.setBlock(POS, Blocks.ACACIA_LOG);
		useItemOn(helper, POS, Direction.UP, ItemStack.EMPTY);
		int count = GameTestSupport.countItems(helper, Items.DIAMOND);
		helper.assertTrue(count == 2, "Expected 2 diamonds, got " + count);
		helper.succeed();
	}

	@GameTest(maxTicks = 20)
	public void executeMoveAndMoveTowardsFace(GameTestHelper helper) {
		helper.setBlock(POS, Blocks.DARK_OAK_LOG);
		useItemOn(helper, POS, Direction.UP, ItemStack.EMPTY);
		helper.assertBlockPresent(Blocks.GOLD_BLOCK, POS.above(4));
		GameTestSupport.assertItemEntityY(helper, Items.DIAMOND, POS.getY() + 2.5, 0.2);
		helper.succeed();
	}

	@GameTest(maxTicks = 20)
	public void setItemAndCooldown(GameTestHelper helper) {
		helper.setBlock(POS, Blocks.GOLD_BLOCK);
		ServerPlayer player = useItemOn(helper, POS, Direction.UP, new ItemStack(Items.STICK));
		helper.assertTrue(player.getMainHandItem().is(Items.DIAMOND), "Expected diamond in hand, got " + player.getMainHandItem());
		helper.assertTrue(
				player.getCooldowns().isOnCooldown(new ItemStack(Items.STICK)),
				"Expected a cooldown on the consumed stick"
		);
		helper.succeed();
	}

	@GameTest(maxTicks = 20)
	public void damageItemDamagesHeldTool(GameTestHelper helper) {
		helper.setBlock(POS, Blocks.IRON_BLOCK);
		ServerPlayer player = useItemOn(helper, POS, Direction.UP, new ItemStack(Items.DIAMOND_SWORD));
		ItemStack hand = player.getMainHandItem();
		helper.assertTrue(hand.is(Items.DIAMOND_SWORD), "Expected the sword to stay, got " + hand);
		helper.assertTrue(hand.getDamageValue() == 3, "Expected 3 damage, got " + hand.getDamageValue());
		helper.succeed();
	}

	@GameTest(maxTicks = 20)
	public void insertAndExtractContainerItems(GameTestHelper helper) {
		helper.setBlock(POS, Blocks.BARREL);
		BarrelBlockEntity barrel = (BarrelBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(POS));
		barrel.setItem(0, new ItemStack(Items.EMERALD));
		useItemOn(helper, POS, Direction.UP, ItemStack.EMPTY);
		int diamonds = 0;
		int emeralds = 0;
		for (int i = 0; i < barrel.getContainerSize(); i++) {
			ItemStack stack = barrel.getItem(i);
			if (stack.is(Items.DIAMOND)) {
				diamonds += stack.getCount();
			}
			if (stack.is(Items.EMERALD)) {
				emeralds += stack.getCount();
			}
		}
		helper.assertTrue(diamonds == 5, "Expected 5 inserted diamonds, got " + diamonds);
		helper.assertTrue(emeralds == 0, "Expected the emerald to be extracted, got " + emeralds);
		helper.succeed();
	}

	@GameTest(maxTicks = 20)
	public void cycleStateAndDropXp(GameTestHelper helper) {
		helper.setBlock(POS, Blocks.OAK_STAIRS);
		useItemOn(helper, POS, Direction.UP, ItemStack.EMPTY);
		helper.assertBlockProperty(POS, BlockStateProperties.HALF, Half.TOP);
		helper.assertEntityPresent(EntityTypes.EXPERIENCE_ORB, POS, 2);
		helper.succeed();
	}

	@GameTest(maxTicks = 20)
	public void preventDefaultKeepsInputs(GameTestHelper helper) {
		helper.setBlock(POS, Blocks.DEEPSLATE);
		ServerPlayer player = useItemOn(helper, POS, Direction.UP, new ItemStack(Items.STICK, 2));
		ItemStack hand = player.getMainHandItem();
		helper.assertTrue(hand.is(Items.STICK) && hand.getCount() == 2, "Expected both sticks to remain, got " + hand);
		helper.succeed();
	}

	@GameTest(maxTicks = 20)
	public void explodeActionBreaksBlock(GameTestHelper helper) {
		helper.setBlock(POS, Blocks.DIRT);
		useItemOn(helper, POS, Direction.UP, ItemStack.EMPTY);
		helper.assertBlockNotPresent(Blocks.DIRT, POS);
		helper.succeed();
	}

	private static ServerPlayer useItemOn(GameTestHelper helper, BlockPos pos, Direction direction, ItemStack held) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		BlockPos absolute = helper.absolutePos(pos);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute), direction, absolute, false);
		player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
		return player;
	}
}
