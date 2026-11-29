package snownee.lychee.recipes;

import java.util.Optional;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.advancements.predicates.entity.EntityPredicate;
import net.minecraft.advancements.predicates.entity.EntityTypePredicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import snownee.lychee.RecipeSerializers;
import snownee.lychee.RecipeTypes;
import snownee.lychee.util.context.LycheeContext;
import snownee.lychee.util.recipe.ILycheeRecipe;
import snownee.lychee.util.recipe.LycheeRecipe;
import snownee.lychee.util.recipe.LycheeRecipeCommonProperties;


public class EntityTickingRecipe extends LycheeRecipe<LycheeContext> {
	private final EntityPredicate predicate;
	private final Optional<EntityTypePredicate> entityType;
	private final int interval;

	public EntityTickingRecipe(LycheeRecipeCommonProperties commonProperties, EntityTickingPredicate predicate, int interval) {
		super(commonProperties);
		this.predicate = predicate.predicate();
		this.entityType = predicate.entityType();
		this.interval = interval;
		onConstructed();
	}

	public EntityTickingRecipe(LycheeRecipeCommonProperties commonProperties, EntityPredicate predicate, int interval) {
		this(commonProperties, new EntityTickingPredicate(predicate, Optional.empty()), interval);
	}

	public EntityPredicate predicate() {
		return predicate;
	}

	/**
	 * The entity type part of {@link #predicate()}. Recipes are indexed by entity type, so the type check is not repeated
	 * when the recipe is applied to a ticking entity.
	 */
	public Optional<EntityTypePredicate> entityType() {
		return entityType;
	}

	public int interval() {
		return interval;
	}

	@Override
	public boolean matches(LycheeContext context, Level level) {
		return true;
	}

	@Override
	public RecipeSerializer<? extends ILycheeRecipe<LycheeContext>> getSerializer() {
		return RecipeSerializers.ENTITY_TICKING;
	}

	@Override
	public EntityTickingRecipeType getType() {
		return RecipeTypes.ENTITY_TICKING;
	}

	public static final MapCodec<EntityTickingRecipe> CODEC =
			RecordCodecBuilder.mapCodec(instance -> instance.group(
					LycheeRecipeCommonProperties.SIMPLE_MAP_CODEC.forGetter(EntityTickingRecipe::commonProperties),
					EntityTickingPredicate.CODEC.fieldOf("entity")
							.validate(EntityTickingPredicate::validate)
							.forGetter($ -> new EntityTickingPredicate($.predicate, $.entityType)),
					ExtraCodecs.POSITIVE_INT.optionalFieldOf("interval", 1).forGetter(EntityTickingRecipe::interval)
			).apply(instance, (commonProperties, predicate, interval) -> new EntityTickingRecipe(commonProperties, predicate, interval)));

	public static final StreamCodec<RegistryFriendlyByteBuf, EntityTickingRecipe> STREAM_CODEC =
			StreamCodec.composite(
					LycheeRecipeCommonProperties.STREAM_CODEC,
					EntityTickingRecipe::commonProperties,
					ByteBufCodecs.fromCodecWithRegistries(EntityPredicate.CODEC),
					EntityTickingRecipe::predicate,
					ByteBufCodecs.VAR_INT,
					EntityTickingRecipe::interval,
					EntityTickingRecipe::new);

	/**
	 * The entity predicate of a recipe together with its entity type part, which {@link EntityPredicate} no longer
	 * exposes since it is stored as an opaque map of sub-predicates. The type is decoded from the same map entry that
	 * the predicate codec reads, so it costs nothing extra to keep.
	 */
	public record EntityTickingPredicate(EntityPredicate predicate, Optional<EntityTypePredicate> entityType) {
		public static final Codec<EntityTickingPredicate> CODEC = new Codec<>() {
			@Override
			public <T> DataResult<Pair<EntityTickingPredicate, T>> decode(DynamicOps<T> ops, T input) {
				return EntityPredicate.CODEC.decode(ops, input)
						.flatMap(pair -> entityType(ops, input)
								.map(type -> Pair.of(new EntityTickingPredicate(pair.getFirst(), type), pair.getSecond())));
			}

			@Override
			public <T> DataResult<T> encode(EntityTickingPredicate input, DynamicOps<T> ops, T prefix) {
				return EntityPredicate.CODEC.encode(input.predicate, ops, prefix);
			}
		};

		public DataResult<EntityTickingPredicate> validate() {
			if (entityType.isEmpty() || entityType.get().types().size() == 0) {
				return DataResult.error(() -> "EntityPredicate must have at least one entity type");
			}
			return DataResult.success(this);
		}

		private static <T> DataResult<Optional<EntityTypePredicate>> entityType(DynamicOps<T> ops, T input) {
			return ops.getMap(input).flatMap(map -> {
				T type = map.get(ops.createString(entityTypeKey()));
				if (type == null) {
					return DataResult.success(Optional.empty());
				}
				return EntityTypePredicate.CODEC.parse(ops, type).map(Optional::of);
			});
		}

		private static String entityTypeKey() {
			return BuiltInRegistries.ENTITY_SUB_PREDICATE_TYPE.getKey(EntityTypePredicate.CODEC).toString();
		}
	}
}
