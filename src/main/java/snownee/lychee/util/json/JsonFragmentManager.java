package snownee.lychee.util.json;

import java.io.FileNotFoundException;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import snownee.lychee.Lychee;

public class JsonFragmentManager {
	public static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().setLenient().create();
	protected final ResourceManager resourceManager;
	protected final FileToIdConverter idConverter;
	protected final JsonFragment.Context context = new JsonFragment.Context(this::getOrLoad, Maps.newHashMap());
	private final Map<Identifier, JsonElement> fragments = Maps.newHashMap();
	private final Set<JsonElement> processed = Sets.newIdentityHashSet();
	private final Set<Identifier> failedFragments = Sets.newLinkedHashSet();
	private @Nullable Source currentSource;

	public JsonFragmentManager(ResourceManager resourceManager) {
		this(resourceManager, "lychee_fragment");
	}

	public JsonFragmentManager(ResourceManager resourceManager, String directory) {
		this.resourceManager = resourceManager;
		idConverter = FileToIdConverter.json(directory);
	}

	public void process(JsonElement json) {
		process(json, null);
	}

	public void process(JsonElement json, @Nullable Source source) {
		if (processed.contains(json)) {
			return;
		}
		currentSource = source;
		failedFragments.clear();
		try {
			processed.add(json);
			context.vars().clear();
			JsonFragment.process(json, context);
			if (!failedFragments.isEmpty()) {
				Lychee.LOGGER.error("Failed to load fragments {}" + describe(source, json), failedFragments);
			}
		} catch (Exception e) {
			Lychee.LOGGER.error("Failed to process fragments" + describe(source, json), e);
		} finally {
			currentSource = null;
			failedFragments.clear();
		}
	}

	private static String describe(@Nullable Source source, JsonElement json) {
		return source == null ? ":\n" + GSON.toJson(json) : source.describe();
	}

	public @Nullable JsonElement getOrLoad(Identifier id) {
		return fragments.computeIfAbsent(
				id, k -> {
					try {
						JsonObject fragment = GSON.fromJson(
								resourceManager.getResourceOrThrow(idConverter.idToFile(k)).openAsReader(),
								JsonObject.class);
						return Objects.requireNonNull(fragment.get("value"));
					} catch (FileNotFoundException e) {
						// A missing fragment is a valid outcome: not every object with a "@" key is an anchor.
						// Vanilla crafting recipes, for example, use "@" as a pattern symbol in their "key" map.
						Lychee.LOGGER.debug("No fragment {}{}", k, currentSource == null ? "" : " referenced by " + currentSource.file());
						return null;
					} catch (Exception e) {
						failedFragments.add(k);
						Lychee.LOGGER.error("Failed to load fragment {}{}", k, currentSource == null ? "" : " referenced by " + currentSource.file(), e);
						return null;
					}
				});
	}

	/**
	 * The file that is being processed, used to report errors with enough context to locate the source.
	 */
	public record Source(Identifier file, @Nullable String packId, String content) {
		public String describe() {
			return "\nFile: " + file + (packId == null ? "" : "\nPack: " + packId) + "\nContent:\n" + content;
		}
	}
}
