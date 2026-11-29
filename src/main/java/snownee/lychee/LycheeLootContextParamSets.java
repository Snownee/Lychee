package snownee.lychee;

import java.util.function.Consumer;
import java.util.function.Predicate;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKeySet;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

public final class LycheeLootContextParamSets {
	private static ContextKeySet register(String name, Consumer<ContextKeySet.Builder> consumer) {
		var builder = new ContextKeySet.Builder();
		consumer.accept(builder);
		return Registry.register(BuiltInRegistries.CONTEXT_KEY_SET, Identifier.parse(name), builder.build());
	}

	public static final ContextKeySet ALL = register(
			"lychee:all", $ -> {
				$.required(LootContextParams.ORIGIN);
				LootContextKeys.ALL.values().stream().filter(Predicate.not(LootContextParams.ORIGIN::equals)).forEach($::optional);
			});

	public static final ContextKeySet ITEM_BURNING =
			register(
					"lychee:item_burning",
					$ -> $.required(LootContextParams.ORIGIN).required(LootContextParams.THIS_ENTITY)
			);

	public static final ContextKeySet ITEM_INSIDE = register(
			"lychee:item_inside",
			$ -> $.required(LootContextParams.ORIGIN)
					.required(LootContextParams.THIS_ENTITY)
					.required(LootContextParams.BLOCK_STATE)
					.required(LootContextKeys.BLOCK_POS)
					.optional(LootContextParams.BLOCK_ENTITY)
	);

	public static final ContextKeySet BLOCK_INTERACTION = register(
			"lychee:block_interaction",
			$ -> $.required(LootContextParams.ORIGIN)
					.required(LootContextParams.THIS_ENTITY)
					.required(LootContextParams.BLOCK_STATE)
					.required(LootContextKeys.BLOCK_POS)
					.optional(LootContextParams.BLOCK_ENTITY)
					.required(LootContextKeys.DIRECTION)
	);

	public static final ContextKeySet ANVIL_CRAFTING = register(
			"lychee:anvil_crafting",
			$ -> $.required(LootContextParams.ORIGIN)
					.required(LootContextParams.THIS_ENTITY)
					.optional(LootContextParams.BLOCK_STATE)
					.optional(LootContextKeys.BLOCK_POS)
					.optional(LootContextParams.BLOCK_ENTITY)
	);

	public static final ContextKeySet BLOCK_CRUSHING = register(
			"lychee:block_crushing",
			$ -> $.required(LootContextParams.ORIGIN)
					.required(LootContextParams.THIS_ENTITY)
					.required(LootContextParams.BLOCK_STATE)
					.required(LootContextKeys.BLOCK_POS)
					.optional(LootContextParams.BLOCK_ENTITY)
	);

	public static final ContextKeySet LIGHTNING_CHANNELING = register(
			"lychee:lightning_channeling",
			$ -> $.required(LootContextParams.ORIGIN).required(LootContextParams.THIS_ENTITY)
	);

	public static final ContextKeySet ITEM_EXPLODING = register(
			"lychee:item_exploding",
			$ -> $.required(LootContextParams.ORIGIN).required(LootContextParams.EXPLOSION_RADIUS)
	);

	public static final ContextKeySet BLOCK_ONLY = register(
			"lychee:block_only",
			$ -> $.required(LootContextParams.ORIGIN)
					.required(LootContextParams.BLOCK_STATE)
					.optional(LootContextKeys.BLOCK_POS)
					.optional(LootContextParams.BLOCK_ENTITY)
	);

	public static final ContextKeySet CRAFTING = register(
			"lychee:crafting",
			$ -> $.optional(LootContextParams.ORIGIN).optional(LootContextParams.THIS_ENTITY)
	);

	public static final ContextKeySet ENTITY_TICKING =
			register(
					"lychee:entity_ticking",
					$ -> $.required(LootContextParams.ORIGIN).required(LootContextParams.THIS_ENTITY)
			);
}
