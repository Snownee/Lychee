package snownee.lychee.gametest;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import snownee.lychee.util.recipe.LycheeRecipeType;

/**
 * Helpers shared by the in-game tests.
 * <p>
 * Every {@link LycheeRecipeType} has a fixture recipe at
 * {@code data/lychee_gametest/recipe/<type path>.json}, so a newly registered type fails the loading test
 * until its fixture is added.
 */
public final class GameTestSupport {
	public static final String FIXTURE_NAMESPACE = "lychee_gametest";

	private GameTestSupport() {
	}

	public static Identifier fixtureId(LycheeRecipeType<?> type) {
		return Identifier.fromNamespaceAndPath(FIXTURE_NAMESPACE, type.id.getPath());
	}

	public static void assertFixtureLoaded(GameTestHelper helper, LycheeRecipeType<?> type) {
		Identifier expected = fixtureId(type);
		boolean loaded = type.recipes().stream().anyMatch(it -> it.id().identifier().equals(expected));
		helper.assertTrue(loaded, "Missing fixture recipe " + expected + " for " + type.id);
	}

	public static List<ItemEntity> itemEntities(GameTestHelper helper, Item item) {
		BlockPos origin = helper.absolutePos(BlockPos.ZERO);
		return helper.getEntities(EntityTypes.ITEM, BlockPos.ZERO, 8.0)
				.stream()
				.filter(it -> {
					double x = it.getX() - origin.getX();
					double y = it.getY() - origin.getY();
					double z = it.getZ() - origin.getZ();
					return x >= -1 && x <= 9 && y >= -1 && y <= 9 && z >= -1 && z <= 9;
				})
				.filter(it -> it.getItem().is(item))
				.toList();
	}

	public static int countItems(GameTestHelper helper, Item item) {
		return itemEntities(helper, item).stream().mapToInt(it -> it.getItem().getCount()).sum();
	}

	public static void assertItemEntityY(GameTestHelper helper, Item item, double expectedY, double tolerance) {
		List<ItemEntity> entities = itemEntities(helper, item);
		helper.assertTrue(!entities.isEmpty(), "Expected an item entity of " + item);
		double y = entities.getFirst().getY() - helper.absolutePos(BlockPos.ZERO).getY();
		helper.assertTrue(
				Math.abs(y - expectedY) <= tolerance,
				"Expected " + item + " at Y " + expectedY + " (±" + tolerance + "), got " + y
		);
	}
}
