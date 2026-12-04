package snownee.lychee.util;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

import com.google.gson.JsonElement;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.ExtraCodecs;
import snownee.kiwi.util.resource.AlternativesFileToIdConverter;
import snownee.kiwi.util.resource.OneTimeLoader;
import snownee.lychee.Lychee;
import snownee.lychee.LycheeConfig;
import snownee.lychee.util.json.JsonFragmentManager;

/**
 * Wraps the resource manager of a registry loading task, applying JSON fragments to recipe files and exposing
 * YAML recipes as JSON resources.
 */
public final class RecipeResourceManager implements ResourceManager {
	private static final String RECIPE_DIR = Registries.elementsDirPath(Registries.RECIPE);

	private final ResourceManager delegate;
	private final RegistryOps.RegistryInfoLookup registryLookup;
	private @Nullable JsonFragmentManager fragmentManager;
	private @Nullable Map<Identifier, Resource> yamlResources;

	public RecipeResourceManager(ResourceManager delegate, RegistryOps.RegistryInfoLookup registryLookup) {
		this.delegate = delegate;
		this.registryLookup = registryLookup;
	}

	@Override
	public Set<String> getNamespaces() {
		return delegate.getNamespaces();
	}

	@Override
	public Optional<Resource> getResource(Identifier id) {
		return delegate.getResource(id);
	}

	@Override
	public List<Resource> getResourceStack(Identifier id) {
		return delegate.getResourceStack(id);
	}

	@Override
	public Map<Identifier, Resource> listResources(String path, Selector selector) {
		Map<Identifier, Resource> resources = delegate.listResources(path, selector);
		if (!RECIPE_DIR.equals(path)) {
			return resources;
		}
		Map<Identifier, Resource> result = new HashMap<>(resources);
		if (LycheeConfig.enableFragment) {
			if (fragmentManager == null) {
				fragmentManager = new JsonFragmentManager(delegate);
			}
			result.replaceAll(this::applyFragments);
		}
		result.putAll(yamlResources());
		return result;
	}

	@Override
	public Map<Identifier, List<Resource>> listResourceStacks(String path, Selector selector) {
		return delegate.listResourceStacks(path, selector);
	}

	@Override
	public Stream<PackResources> listPacks() {
		return delegate.listPacks();
	}

	private Resource applyFragments(Identifier id, Resource resource) {
		String content;
		try {
			content = resource.readAllAsString();
		} catch (IOException e) {
			Lychee.LOGGER.error("Failed to read recipe {} from pack {}", id, resource.sourcePackId(), e);
			throw new UncheckedIOException(e);
		}
		var source = new JsonFragmentManager.Source(id, resource.sourcePackId(), content);
		JsonElement json;
		try {
			json = JsonFragmentManager.GSON.fromJson(content, JsonElement.class);
			fragmentManager.process(json, source);
		} catch (RuntimeException e) {
			Lychee.LOGGER.error("Failed to apply fragments to recipe" + source.describe(), e);
			throw e;
		}
		byte[] data = JsonFragmentManager.GSON.toJson(json).getBytes(StandardCharsets.UTF_8);
		return new Resource(resource.source(), () -> new ByteArrayInputStream(data), resource::metadata);
	}

	private Map<Identifier, Resource> yamlResources() {
		if (!LycheeConfig.enableYamlRecipes) {
			return Map.of();
		}
		if (yamlResources == null) {
			yamlResources = loadYamlResources();
		}
		return yamlResources;
	}

	private Map<Identifier, Resource> loadYamlResources() {
		AlternativesFileToIdConverter lister = new AlternativesFileToIdConverter(RECIPE_DIR, List.of(".yaml"));
		Map<Identifier, Resource> files = lister.listMatchingResources(delegate);
		Map<Identifier, JsonElement> recipes = OneTimeLoader.load(
				delegate,
				lister,
				ExtraCodecs.JSON,
				new OneTimeLoader.Context(registryLookup));
		Map<Identifier, Resource> result = new HashMap<>(recipes.size());
		for (Map.Entry<Identifier, JsonElement> entry : recipes.entrySet()) {
			Identifier id = entry.getKey();
			Identifier file = lister.idToFile(id);
			Resource source = files.get(file);
			if (source == null) {
				continue;
			}
			JsonElement json = entry.getValue();
			if (fragmentManager != null) {
				fragmentManager.process(
						json,
						new JsonFragmentManager.Source(file, source.sourcePackId(), JsonFragmentManager.GSON.toJson(json)));
			}
			byte[] data = JsonFragmentManager.GSON.toJson(json).getBytes(StandardCharsets.UTF_8);
			result.putIfAbsent(
					id.withPath(RECIPE_DIR + "/" + id.getPath() + ".json"),
					new Resource(source.source(), () -> new ByteArrayInputStream(data), source::metadata));
		}
		return result;
	}
}
