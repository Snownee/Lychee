package snownee.lychee.util.codec;

import java.util.List;
import java.util.Optional;

import com.google.common.base.Preconditions;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JavaOps;

import net.minecraft.advancements.predicates.BlockPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.phys.Vec3;
import snownee.kiwi.util.codec.KCodecs;
import snownee.lychee.action.AddItemCooldown;
import snownee.lychee.action.Delay;
import snownee.lychee.action.DropItem;
import snownee.lychee.action.DropXp;
import snownee.lychee.action.Execute;
import snownee.lychee.action.Move;
import snownee.lychee.action.PlaceBlock;
import snownee.lychee.action.SetBlock;
import snownee.lychee.action.input.CopyComponent;
import snownee.lychee.action.input.RemoveComponent;
import snownee.lychee.util.action.PostAction;
import snownee.lychee.util.action.PostActionCommonProperties;

public interface ActionParsers {
	class Place implements LycheeParser<PlaceBlock> {
		@Override
		public DataResult<PlaceBlock> parse(Context context, StringReader reader) {
			DataResult<BlockPredicate> blockResult = LycheeParserUtils.readParam(
					reader,
					r -> LycheeParserUtils.readBlock(context.lookupOrThrow(Registries.BLOCK), reader, false)).orElseThrow();
			if (blockResult.isError()) {
				return DataResult.error(blockResult.error().orElseThrow().messageSupplier());
			}
			BlockPos offset = BlockPos.ZERO;
			Optional<DataResult<BlockPos>> offsetResult = LycheeParserUtils.readParam(reader, LycheeParserUtils::readPos);
			if (offsetResult.isPresent() && offsetResult.get().isSuccess()) {
				offset = offsetResult.get().getOrThrow();
			}
			return DataResult.success(new PlaceBlock(PostActionCommonProperties.EMPTY, blockResult.getOrThrow(), offset, false));
		}
	}

	class SetBlockParser implements LycheeParser<SetBlock> {
		@Override
		public DataResult<SetBlock> parse(Context context, StringReader reader) {
			DataResult<BlockPredicate> blockResult = LycheeParserUtils.readParam(
					reader,
					r -> LycheeParserUtils.readBlock(context.lookupOrThrow(Registries.BLOCK), reader, false)).orElseThrow();
			return blockResult.map(block -> new SetBlock(PostActionCommonProperties.EMPTY, block));
		}
	}

	class MoveParser implements LycheeParser<Move> {
		@Override
		public DataResult<Move> parse(Context context, StringReader reader) {
			DataResult<Vec3> vecResult = LycheeParserUtils.readParam(reader, LycheeParserUtils::readVec3).orElseThrow();
			return vecResult.map(vec -> new Move(PostActionCommonProperties.EMPTY, vec, ""));
		}
	}

	class Drop implements LycheeParser<PostAction> {
		@Override
		public DataResult<PostAction> parse(Context context, StringReader reader) {
			DataResult<ItemStackTemplate> itemResult = LycheeParserUtils.readParam(
					reader,
					r -> KCodecs.tryCatch(() -> ParsedItem.read(reader).template())).orElseThrow();
			if (itemResult.isSuccess()) {
				return itemResult.map(item -> new DropItem(PostActionCommonProperties.EMPTY, item));
			}
			DataResult<Integer> xpResult = LycheeParserUtils.readParam(
					reader,
					r -> KCodecs.tryCatch(() -> {
						int i = r.readInt();
						r.expect('x');
						r.expect('p');
						Preconditions.checkArgument(i > 0, "XP must be positive");
						return i;
					})).orElseThrow();
			if (xpResult.isSuccess()) {
				return xpResult.map(xp -> new DropXp(PostActionCommonProperties.EMPTY, xp));
			}
			return DataResult.error(() -> "Failed to parse drop action: <Item: %s; XP: %s>".formatted(
					itemResult.error().orElseThrow().message(),
					xpResult.error().orElseThrow().message()));
		}
	}

	class Run implements LycheeParser<Execute> {
		@Override
		public DataResult<Execute> parse(Context context, StringReader reader) {
			DataResult<String> result = LycheeParserUtils.readParam(
					reader,
					r -> KCodecs.tryCatch(reader::readQuotedString)).orElseThrow();
			return result.map(s -> new Execute(PostActionCommonProperties.EMPTY, s, false));
		}
	}

	class DelayParser implements LycheeParser<Delay> {
		@Override
		public DataResult<Delay> parse(Context context, StringReader reader) {
			DataResult<Float> result = LycheeParserUtils.readParam(
					reader,
					r -> KCodecs.tryCatch(() -> {
						float f = r.readFloat();
						Preconditions.checkArgument(f > 0, "Delay must be positive");
						return f;
					})).orElseThrow();
			return result.map(f -> new Delay(PostActionCommonProperties.EMPTY, f));
		}
	}

	class ItemCooldown implements LycheeParser<AddItemCooldown> {
		@Override
		public DataResult<AddItemCooldown> parse(Context context, StringReader reader) {
			DataResult<Float> result = LycheeParserUtils.readParam(
					reader,
					r -> KCodecs.tryCatch(() -> {
						float f = r.readFloat();
						Preconditions.checkArgument(f > 0, "Cooldown must be positive");
						return f;
					})).orElseThrow();
			return result.map(f -> new AddItemCooldown(PostActionCommonProperties.EMPTY, f, Optional.empty()));
		}
	}

	class CopyComponentParser implements LycheeParser<CopyComponent> {
		@Override
		public DataResult<CopyComponent> parse(Context context, StringReader reader) {
			DataResult<List<DataComponentType<?>>> result = LycheeParserUtils.readParam(
					reader,
					ActionParsers::readComponents).orElseThrow();
			return result.map(components -> new CopyComponent(
					PostActionCommonProperties.EMPTY,
					components,
					CopyComponent.DEFAULT_SOURCE,
					CopyComponent.DEFAULT_TARGET));
		}
	}

	class RemoveComponentParser implements LycheeParser<RemoveComponent> {
		@Override
		public DataResult<RemoveComponent> parse(Context context, StringReader reader) {
			DataResult<List<DataComponentType<?>>> result = LycheeParserUtils.readParam(
					reader,
					ActionParsers::readComponents).orElseThrow();
			return result.map(components -> new RemoveComponent(
					PostActionCommonProperties.EMPTY,
					components,
					RemoveComponent.DEFAULT_TARGET));
		}
	}

	/**
	 * Components are given as {@code *} or a comma separated list of component ids, e.g. {@code minecraft:custom_name,my_mod:my_component}.
	 * Ids without a namespace default to {@code minecraft}. Both are handed to {@link LycheeCodecs#WILDCARD_COMPONENTS} for parsing.
	 */
	private static DataResult<List<DataComponentType<?>>> readComponents(StringReader reader) throws CommandSyntaxException {
		String s = LycheeParserUtils.readStringUntil(reader, c -> c == ' ');
		return LycheeCodecs.WILDCARD_COMPONENTS.parse(JavaOps.INSTANCE, s.equals("*") ? s : List.of(s.split(",")));
	}
}
