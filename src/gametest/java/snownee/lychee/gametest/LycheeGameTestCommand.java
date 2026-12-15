package snownee.lychee.gametest;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestBatch;
import net.minecraft.gametest.framework.GameTestBatchFactory;
import net.minecraft.gametest.framework.GameTestBatchListener;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.gametest.framework.GameTestTicker;
import net.minecraft.gametest.framework.RetryOptions;
import net.minecraft.gametest.framework.StructureUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.TestInstanceBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Dev-only command that runs the Lychee GameTests one at a time in a visible client world while
 * showing progress on a boss bar.
 * <p>
 * Every test is placed at the same anchor position. Each test gets its own runner and batch, so the
 * command can pause between tests and clear the test area as soon as a test finishes. Test framework
 * chat is muted while the sequence is active; only the final summary is sent to chat.
 */
public final class LycheeGameTestCommand {
	private static final String TEST_MOD_ID = "lychee_gametest";
	private static final int DEFAULT_PAUSE_TICKS = 5;
	private static final int MAX_PAUSE_TICKS = 20 * 60;
	private static final int COMPLETION_LINGER_TICKS = 60;
	private static Sequence sequence;

	private LycheeGameTestCommand() {
	}

	public static boolean shouldSuppressTestChat() {
		return sequence != null && sequence.isChatSuppressed();
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("lychee_gametest")
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.then(Commands.literal("runall")
						.executes(context -> runAll(context, DEFAULT_PAUSE_TICKS))
						.then(Commands.argument("pauseTicks", IntegerArgument.integer(0, MAX_PAUSE_TICKS))
								.executes(context -> runAll(context, IntegerArgument.getInteger(context, "pauseTicks")))))
				.then(Commands.literal("stop").executes(LycheeGameTestCommand::stop)));
	}

	private static int runAll(CommandContext<CommandSourceStack> context, int pauseTicks) {
		CommandSourceStack source = context.getSource();
		if (sequence != null) {
			if (sequence.isDone()) {
				sequence.dispose();
			} else {
				source.sendFailure(Component.literal("A lychee_gametest sequence is already running; use /lychee_gametest stop"));
				return 0;
			}
		}

		MinecraftServer server = source.getServer();
		Registry<GameTestInstance> registry = server.registryAccess().lookupOrThrow(Registries.TEST_INSTANCE);
		List<Holder.Reference<GameTestInstance>> holders = registry.listElements()
				.filter(holder -> holder.key().identifier().getNamespace().equals(TEST_MOD_ID))
				.sorted(Comparator.comparing(holder -> holder.key().identifier().toString()))
				.toList();
		if (holders.isEmpty()) {
			source.sendFailure(Component.literal("No lychee_gametest test instances are registered"));
			return 0;
		}

		Vec3 referencePosition = sourcePosition(source);
		List<GameTestInfo> tests = new ArrayList<>();
		Map<ResourceKey<Level>, BlockPos> anchors = new HashMap<>();
		for (Holder.Reference<GameTestInstance> holder : holders) {
			ResourceKey<Level> dimension = holder.value().dimension();
			ServerLevel level = server.getLevel(dimension);
			if (level == null) {
				source.sendFailure(Component.literal("Skipping " + holder.key().identifier() + ": dimension is not loaded"));
				continue;
			}
			anchors.computeIfAbsent(dimension, ignored -> findAnchor(level, referencePosition));
			tests.add(new GameTestInfo(holder, Rotation.NONE, level, RetryOptions.noRetries()));
		}
		if (tests.isEmpty()) {
			source.sendFailure(Component.literal("No lychee_gametest tests can run in the loaded dimensions"));
			return 0;
		}

		ServerBossEvent bossBar = new ServerBossEvent(
				UUID.randomUUID(),
				Component.literal("Lychee GameTests 0/" + tests.size() + " | starting"),
				BossBarColor.YELLOW,
				BossBarOverlay.PROGRESS);
		bossBar.setProgress(0.0F);
		bossBar.setVisible(true);
		ServerPlayer player = source.getPlayer();
		if (player != null) {
			bossBar.addPlayer(player);
		} else {
			server.getPlayerList().getPlayers().forEach(bossBar::addPlayer);
		}
		sequence = new Sequence(source, server, tests, anchors, pauseTicks, bossBar);
		return 1;
	}

	private static int stop(CommandContext<CommandSourceStack> context) {
		if (sequence == null) {
			context.getSource().sendFailure(Component.literal("No lychee_gametest sequence is running"));
			return 0;
		}
		sequence.stop(true);
		return 1;
	}

	public static void onServerTick(MinecraftServer server) {
		Sequence active = sequence;
		if (active != null && active.server == server) {
			active.tick();
		}
	}

	public static void onServerStopping(MinecraftServer server) {
		Sequence active = sequence;
		if (active != null && active.server == server) {
			active.stop(false);
		} else {
			GameTestTicker.SINGLETON.clear();
		}
	}

	private static Vec3 sourcePosition(CommandSourceStack source) {
		ServerPlayer player = source.getPlayer();
		return player != null ? player.position() : source.getPosition();
	}

	/**
	 * Same placement rule as vanilla's {@code /test run}: the test block goes above the surface, three blocks
	 * towards +Z from the command source position. It is computed once per dimension and reused for every test, so
	 * the whole sequence runs in the same spot.
	 */
	private static BlockPos findAnchor(ServerLevel level, Vec3 referencePosition) {
		BlockPos pos = BlockPos.containing(referencePosition);
		BlockPos heightProbe = new BlockPos(pos.getX(), 384, pos.getZ());
		level.getChunk(heightProbe);
		int surfaceY = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, heightProbe).getY();
		BlockPos anchor = new BlockPos(pos.getX(), surfaceY, pos.getZ() + 3);
		level.getChunk(anchor);
		return anchor;
	}

	private static void clearArea(GameTestInfo test) {
		if (test == null || test.getTestBlockPos() == null) {
			return;
		}
		ServerLevel level = test.getLevel();
		if (level.getBlockEntity(test.getTestBlockPos()) instanceof TestInstanceBlockEntity blockEntity) {
			StructureUtils.clearSpaceForStructure(blockEntity.getTestBoundingBox(), level);
			level.destroyBlock(blockEntity.getBlockPos(), false);
		}
	}

	private static String shortTestName(Identifier id) {
		String path = id.getPath();
		return path.length() <= 40 ? path : path.substring(0, 37) + "...";
	}

	private static final class Sequence implements GameTestBatchListener {
		private enum State {
			WAITING, RUNNING, DONE, STOPPED
		}

		private final CommandSourceStack source;
		private final MinecraftServer server;
		private final List<GameTestInfo> tests;
		private final Map<ResourceKey<Level>, BlockPos> anchors;
		private final int pauseTicks;
		private final ServerBossEvent bossBar;
		private final List<Identifier> failedIds = new ArrayList<>();
		private GameTestRunner runner;
		private GameTestInfo activeTest;
		private State state = State.WAITING;
		private int nextIndex;
		private int finished;
		private int failed;
		private int waitingTicks;
		private int doneTicksLeft;
		private String lastResult = "";

		private Sequence(
				CommandSourceStack source,
				MinecraftServer server,
				List<GameTestInfo> tests,
				Map<ResourceKey<Level>, BlockPos> anchors,
				int pauseTicks,
				ServerBossEvent bossBar
		) {
			this.source = source;
			this.server = server;
			this.tests = tests;
			this.anchors = anchors;
			this.pauseTicks = pauseTicks;
			this.bossBar = bossBar;
		}

		private boolean isDone() {
			return state == State.DONE;
		}

		private boolean isChatSuppressed() {
			return state == State.WAITING || state == State.RUNNING;
		}

		private void tick() {
			if (state == State.WAITING) {
				if (waitingTicks > 0) {
					waitingTicks--;
					updateWaitingTitle();
					if (waitingTicks > 0) {
						return;
					}
				}
				clearArea(activeTest);
				activeTest = null;
				if (nextIndex >= tests.size()) {
					complete();
				} else {
					startNextTest();
				}
			} else if (state == State.DONE && --doneTicksLeft <= 0) {
				dispose();
			}
		}

		private void startNextTest() {
			if (nextIndex >= tests.size()) {
				complete();
				return;
			}
			GameTestInfo test = tests.get(nextIndex++);
			activeTest = test;
			state = State.RUNNING;
			bossBar.setColor(BossBarColor.YELLOW);
			bossBar.setProgress(finished / (float) tests.size());
			bossBar.setName(Component.literal("Lychee GameTests " + (finished + 1) + "/" + tests.size() + " | " + shortTestName(test.id())));
			GameTestTicker.SINGLETON.clear();
			GameTestRunner.GameTestBatcher batcher = GameTestBatchFactory.fromGameTestInfo(1);
			Collection<GameTestBatch> batches = batcher.batch(List.of(test));
			runner = GameTestRunner.Builder.fromBatches(batches, server)
					.batcher(batcher)
					.newStructureSpawner(this::spawn)
					.build();
			runner.addListener(this);
			runner.start();
		}

		private Optional<GameTestInfo> spawn(GameTestInfo test) {
			if (state != State.RUNNING) {
				return Optional.empty();
			}
			BlockPos anchor = anchors.get(test.getLevel().dimension());
			test.getLevel().getChunk(anchor);
			test.setTestBlockPos(anchor);
			if (test.prepareTestStructure() == null) {
				test.fail(Component.literal("Failed to place test structure at " + anchor.toShortString()));
			}
			test.startExecution(1);
			return Optional.of(test);
		}

		@Override
		public void testBatchStarting(GameTestBatch batch) {
			if (state == State.RUNNING) {
				activeTest = batch.gameTestInfos().iterator().next();
			}
		}

		@Override
		public void testBatchFinished(GameTestBatch batch) {
			if (state != State.RUNNING) {
				return;
			}
			for (GameTestInfo test : batch.gameTestInfos()) {
				finished++;
				boolean testFailed = test.hasFailed();
				if (testFailed) {
					failed++;
					failedIds.add(test.id());
				}
				lastResult = testFailed ? "FAIL" : "PASS";
			}
			bossBar.setProgress(finished / (float) tests.size());
			// Keep the finished scene on screen for the pause duration. The area is cleared only
			// when the countdown expires, right before the next test starts.
			state = State.WAITING;
			waitingTicks = pauseTicks;
			updateWaitingTitle();
		}

		private void updateWaitingTitle() {
			String status;
			if (nextIndex >= tests.size()) {
				status = (tests.size() - failed) + " passed, " + failed + " failed | clearing in " + waitingTicks + "t";
			} else {
				status = lastResult + " | next in " + waitingTicks + "t";
			}
			bossBar.setName(Component.literal("Lychee GameTests " + finished + "/" + tests.size() + " | " + status));
		}

		private void complete() {
			state = State.DONE;
			doneTicksLeft = COMPLETION_LINGER_TICKS;
			bossBar.setProgress(1.0F);
			bossBar.setColor(failed == 0 ? BossBarColor.GREEN : BossBarColor.RED);
			bossBar.setName(Component.literal(
					"Lychee GameTests " + tests.size() + "/" + tests.size() + " | " + (tests.size() - failed) + " passed, " + failed + " failed"));
			String summary = "Lychee GameTests finished: " + (tests.size() - failed) + " passed, " + failed + " failed";
			if (!failedIds.isEmpty()) {
				summary += " | failed: " + failedIds.stream().map(Identifier::toString).collect(Collectors.joining(", "));
			}
			send(summary);
		}

		private void stop(boolean notify) {
			if (state == State.STOPPED) {
				return;
			}
			if (state == State.DONE) {
				dispose();
				if (notify) {
					send("Lychee GameTests already finished");
				}
				return;
			}
			state = State.STOPPED;
			if (runner != null) {
				runner.stop();
			}
			GameTestTicker.SINGLETON.clear();
			clearArea(activeTest);
			activeTest = null;
			removeBossBar();
			if (sequence == this) {
				sequence = null;
			}
			if (notify) {
				send("Stopped after " + finished + "/" + tests.size() + " tests");
			}
		}

		private void dispose() {
			state = State.STOPPED;
			removeBossBar();
			if (sequence == this) {
				sequence = null;
			}
		}

		private void removeBossBar() {
			bossBar.setVisible(false);
			bossBar.removeAllPlayers();
		}

		private void send(String message) {
			source.sendSuccess(() -> Component.literal("[lychee_gametest] " + message), false);
		}
	}
}
