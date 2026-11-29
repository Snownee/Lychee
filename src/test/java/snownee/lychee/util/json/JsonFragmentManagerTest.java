package snownee.lychee.util.json;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.google.common.collect.Maps;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

public class JsonFragmentManagerTest {
	@Test
	public void appliesFragmentFromResourcePack() {
		TestResourceManager resources = new TestResourceManager(Map.of(
				"mymod:lychee_fragment/diamond.json", """
						{
						    "value": { "type": "drop_item", "id": "diamond" }
						}"""));
		JsonElement recipe = json("""
				{
				    "post": [ { "@": "mymod:diamond" } ]
				}""");

		new JsonFragmentManager(resources).process(recipe);

		assertEquals(json("""
				{
				    "post": [ { "type": "drop_item", "id": "diamond" } ]
				}"""), recipe);
	}

	@Test
	public void appliesFragmentFromCustomDirectory() {
		TestResourceManager resources = new TestResourceManager(Map.of(
				"mymod:custom_fragment/diamond.json", """
						{
						    "value": { "type": "drop_item", "id": "diamond" }
						}"""));
		JsonElement recipe = json("""
				{
				    "post": [ { "@": "mymod:diamond" } ]
				}""");

		new JsonFragmentManager(resources, "custom_fragment").process(recipe);

		assertEquals(json("""
				{
				    "post": [ { "type": "drop_item", "id": "diamond" } ]
				}"""), recipe);
	}

	@Test
	public void resolvesNestedFragmentFiles() {
		TestResourceManager resources = new TestResourceManager(Map.of(
				"mymod:lychee_fragment/outer.json", """
						{
						    "value": { "items": [ { "@": "mymod:inner" } ] }
						}""",
				"mymod:lychee_fragment/inner.json", """
						{
						    "value": { "name": "nested" }
						}"""));
		JsonElement recipe = json("""
				{
				    "post": [ { "@": "mymod:outer" } ]
				}""");

		new JsonFragmentManager(resources).process(recipe);

		assertEquals(json("""
				{
				    "post": [ { "items": [ { "name": "nested" } ] } ]
				}"""), recipe);
	}

	@Test
	public void spreadsArrayFragmentFromResourcePack() {
		TestResourceManager resources = new TestResourceManager(Map.of(
				"mymod:lychee_fragment/gem_actions.json", """
						{
						    "value": [
						        { "type": "drop_item", "id": "diamond" },
						        { "type": "drop_item", "id": "emerald" }
						    ]
						}"""));
		JsonElement recipe = json("""
				{
				    "post": [
				        { "type": "drop_item", "id": "sugar" },
				        { "...@": "mymod:gem_actions" },
				        { "type": "drop_item", "id": "apple" }
				    ]
				}""");

		new JsonFragmentManager(resources).process(recipe);

		assertEquals(json("""
				{
				    "post": [
				        { "type": "drop_item", "id": "sugar" },
				        { "type": "drop_item", "id": "diamond" },
				        { "type": "drop_item", "id": "emerald" },
				        { "type": "drop_item", "id": "apple" }
				    ]
				}"""), recipe);
	}

	@Test
	public void cachesLoadedFragments() {
		TestResourceManager resources = new TestResourceManager(Map.of(
				"mymod:lychee_fragment/diamond.json", """
						{
						    "value": { "type": "drop_item", "id": "diamond" }
						}"""));
		JsonFragmentManager manager = new JsonFragmentManager(resources);
		Identifier id = Identifier.parse("mymod:diamond");

		JsonElement first = manager.getOrLoad(id);
		JsonElement second = manager.getOrLoad(id);

		assertSame(first, second);
		assertEquals(1, resources.opens());
	}

	@Test
	public void reusesCachedFragmentWithoutMutatingIt() {
		TestResourceManager resources = new TestResourceManager(Map.of(
				"mymod:lychee_fragment/count.json", """
						{
						    "value": { "count": "$amount" }
						}"""));
		JsonFragmentManager manager = new JsonFragmentManager(resources);
		Identifier id = Identifier.parse("mymod:count");

		JsonElement first = json("""
				{
				    "post": [ { "@": "mymod:count", "amount": 1 } ]
				}""");
		JsonElement second = json("""
				{
				    "post": [ { "@": "mymod:count", "amount": 2 } ]
				}""");
		manager.process(first);
		manager.process(second);

		assertEquals(json("""
				{
				    "post": [ { "count": 1 } ]
				}"""), first);
		assertEquals(json("""
				{
				    "post": [ { "count": 2 } ]
				}"""), second);
		assertEquals(json("""
				{
				    "count": "$amount"
				}"""), manager.getOrLoad(id));
		assertEquals(1, resources.opens());
	}

	@Test
	public void returnsNullForMissingFragment() {
		JsonFragmentManager manager = new JsonFragmentManager(new TestResourceManager(Map.of()));

		assertNull(manager.getOrLoad(Identifier.parse("mymod:missing")));
	}

	@Test
	public void returnsNullForFragmentWithoutValue() {
		TestResourceManager resources = new TestResourceManager(Map.of(
				"mymod:lychee_fragment/broken.json", """
						{
						    "not_value": {}
						}"""));
		JsonFragmentManager manager = new JsonFragmentManager(resources);

		assertNull(manager.getOrLoad(Identifier.parse("mymod:broken")));
	}

	@Test
	public void leavesRecipeUntouchedWhenFragmentIsMissing() {
		JsonFragmentManager manager = new JsonFragmentManager(new TestResourceManager(Map.of()));
		JsonElement recipe = json("""
				{
				    "post": [ { "@": "mymod:missing" } ]
				}""");

		manager.process(recipe);

		assertEquals(json("""
				{
				    "post": [ { "@": "mymod:missing" } ]
				}"""), recipe);
	}

	private static JsonElement json(String json) {
		return JsonParser.parseString(json);
	}

	private static final class TestResourceManager implements ResourceManager {
		private final Map<Identifier, String> files = Maps.newHashMap();
		private final AtomicInteger opens = new AtomicInteger();

		private TestResourceManager(Map<String, String> files) {
			files.forEach((id, content) -> this.files.put(Identifier.parse(id), content));
		}

		private int opens() {
			return opens.get();
		}

		@Override
		public Optional<Resource> getResource(Identifier id) {
			String content = files.get(id);
			if (content == null) {
				return Optional.empty();
			}
			return Optional.of(new Resource(null, () -> {
				opens.incrementAndGet();
				return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
			}));
		}

		@Override
		public Set<String> getNamespaces() {
			return Set.of("mymod");
		}

		@Override
		public List<Resource> getResourceStack(Identifier id) {
			return getResource(id).stream().toList();
		}

		@Override
		public Map<Identifier, Resource> listResources(String path, Predicate<Identifier> filter) {
			return Map.of();
		}

		@Override
		public Map<Identifier, List<Resource>> listResourceStacks(String path, Predicate<Identifier> filter) {
			return Map.of();
		}

		@Override
		public Stream<PackResources> listPacks() {
			return Stream.empty();
		}
	}
}
