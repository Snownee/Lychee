package snownee.lychee.contextual;

import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.core.Holder;
import net.minecraft.util.TriState;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import snownee.lychee.context.ActionContext;
import snownee.lychee.util.context.LycheeContext;
import snownee.lychee.util.contextual.ContextualCondition;
import snownee.lychee.util.contextual.ContextualConditionType;

public record Time(Holder<WorldClock> clock, MinMaxBounds.Ints value, Optional<Long> period) implements ContextualCondition {

	@Override
	public ContextualConditionType<Time> type() {
		return ContextualConditionType.TIME;
	}

	@Override
	public int test(LycheeContext ctx, ActionContext actionContext, int times) {
		return test(ctx.level()) ? times : 0;
	}

	@Override
	public TriState testForTooltips(Level level, @Nullable Player player) {
		return TriState.from(test(level));
	}

	public boolean test(Level level) {
		long time = level.clockManager().getInstance(this.clock).totalTicks();
		if (period.isPresent()) {
			time %= period.get();
		}

		return value.matches((int) time);
	}

	public static class Type implements ContextualConditionType<Time> {
		public static final MapCodec<Time> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
				WorldClock.CODEC.fieldOf("clock").forGetter(Time::clock),
				MinMaxBounds.Ints.CODEC.fieldOf("value").forGetter(Time::value),
				Codec.LONG.optionalFieldOf("period").forGetter(Time::period)
		).apply(instance, Time::new));

		@Override
		public MapCodec<Time> codec() {
			return CODEC;
		}
	}
}
