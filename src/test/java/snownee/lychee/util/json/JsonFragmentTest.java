package snownee.lychee.util.json;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.google.common.collect.Maps;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

import net.minecraft.resources.Identifier;

/**
 * Tests for the JSON fragment syntax documented in {@code fragment.md}.
 * <p>
 * Note that {@code ...@} merges the fragment members into the object <b>containing the anchor object</b>, so the anchor object
 * itself is removed and a throwaway key (such as {@code _}) is used to place it, see {@link #spreadIntoParentObject()}.
 */
public class JsonFragmentTest {
	private static final JsonElement DIAMOND = json("""
			{
			    "type": "drop_item",
			    "id": "diamond"
			}""");
	private static final JsonElement GEMS = json("""
			{
			    "id": "diamond",
			    "count": 3
			}""");

	@Test
	public void replaceCurrentElement() {
		assertEquals(
				json("""
						{
						    "post": [ { "type": "drop_item", "id": "diamond" } ]
						}"""),
				process(
						json("""
								{
								    "post": [ { "@": "mymod:diamond" } ]
								}"""),
						Map.of("mymod:diamond", DIAMOND)));
	}

	@Test
	public void replaceNestedElement() {
		assertEquals(
				json("""
						{
						    "a": { "b": { "type": "drop_item", "id": "diamond" } }
						}"""),
				process(
						json("""
								{
								    "a": { "b": { "@": "mymod:diamond" } }
								}"""),
						Map.of("mymod:diamond", DIAMOND)));
	}

	@Test
	public void spreadIntoParentObject() {
		assertEquals(
				json("""
						{
						    "type": "lychee:block_crushing",
						    "landing_block": "minecraft:basalt",
						    "comment": "Shared by many recipes",
						    "post": [ { "type": "drop_item", "id": "sugar", "count": 3 } ]
						}"""),
				process(
						json("""
								{
								    "type": "lychee:block_crushing",
								    "landing_block": "minecraft:basalt",
								    "_": { "...@": "mymod:common" },
								    "post": [ { "type": "drop_item", "id": "sugar", "count": 3 } ]
								}"""),
						Map.of("mymod:common", json("""
								{
								    "comment": "Shared by many recipes"
								}"""))));
	}

	@Test
	public void spreadIntoArray() {
		assertEquals(
				json("""
						{
						    "post": [
						        { "type": "drop_item", "id": "sugar" },
						        { "type": "drop_item", "id": "diamond" },
						        { "type": "drop_item", "id": "emerald" },
						        { "type": "drop_item", "id": "apple" }
						    ]
						}"""),
				process(
						json("""
								{
								    "post": [
								        { "type": "drop_item", "id": "sugar" },
								        { "...@": "mymod:gem_actions" },
								        { "type": "drop_item", "id": "apple" }
								    ]
								}"""),
						Map.of("mymod:gem_actions", json("""
								[
								    { "type": "drop_item", "id": "diamond" },
								    { "type": "drop_item", "id": "emerald" }
								]"""))));
	}

	@Test
	public void spreadIntoArrayWithVariables() {
		assertEquals(
				json("""
						{
						    "post": [
						        { "id": "diamond", "count": 2 },
						        { "id": "emerald" }
						    ]
						}"""),
				process(
						json("""
								{
								    "post": [ { "...@": "mymod:actions", "count": 2 } ]
								}"""),
						Map.of("mymod:actions", json("""
								[
								    { "id": "diamond", "count": "$count" },
								    { "id": "emerald" }
								]"""))));
	}

	@Test
	public void variableAsWholeValue() {
		assertEquals(
				json("""
						{
						    "post": [ { "type": "drop_item", "id": "diamond", "count": 3 } ]
						}"""),
				process(
						json("""
								{
								    "post": [ { "@": "mymod:gems", "amount": 3 } ]
								}"""),
						Map.of("mymod:gems", json("""
								{
								    "type": "drop_item",
								    "id": "diamond",
								    "count": "$amount"
								}"""))));
	}

	@Test
	public void variableKeepsOriginalJsonType() {
		assertEquals(
				json("""
						{
						    "post": [ { "payload": { "k": 1 }, "flag": true } ]
						}"""),
				process(
						json("""
								{
								    "post": [
								        {
								            "@": "mymod:payload",
								            "payload": { "k": 1 },
								            "flag": true
								        }
								    ]
								}"""),
						Map.of("mymod:payload", json("""
								{
								    "payload": "$payload",
								    "flag": "$flag"
								}"""))));
	}

	@Test
	public void variableInsideString() {
		assertEquals(
				json("""
						{
						    "post": [
						        {
						            "type": "custom",
						            "id": "my_action",
						            "data": { "text": "Amount: 3" }
						        }
						    ]
						}"""),
				process(
						json("""
								{
								    "post": [ { "@": "mymod:label", "amount": 3 } ]
								}"""),
						Map.of("mymod:label", json("""
								{
								    "type": "custom",
								    "id": "my_action",
								    "data": { "text": "Amount: ${amount}" }
								}"""))));
	}

	@Test
	public void multipleVariablesInsideString() {
		assertEquals(
				json("""
						{
						    "post": [ { "text": "1 + 2 = 12" } ]
						}"""),
				process(
						json("""
								{
								    "post": [ { "@": "mymod:text", "a": 1, "b": 2 } ]
								}"""),
						Map.of("mymod:text", json("""
								{
								    "text": "${a} + ${b} = ${a}${b}"
								}"""))));
	}

	@Test
	public void variablesInsideNestedContainers() {
		assertEquals(
				json("""
						{
						    "post": [
						        {
						            "list": [ 1, "pre-x" ],
						            "nested": { "key": "x" }
						        }
						    ]
						}"""),
				process(
						json("""
								{
								    "post": [ { "@": "mymod:any", "a": 1, "b": "x" } ]
								}"""),
						Map.of("mymod:any", json("""
								{
								    "list": [ "$a", "pre-${b}" ],
								    "nested": { "key": "${b}" }
								}"""))));
	}

	@Test
	public void nestedFragments() {
		assertEquals(
				json("""
						{
						    "post": [
						        {
						            "type": "drop_item",
						            "id": "diamond",
						            "items": [ { "name": "nested" } ]
						        }
						    ]
						}"""),
				process(
						json("""
								{
								    "post": [ { "@": "mymod:outer" } ]
								}"""),
						Map.of(
								"mymod:outer", json("""
										{
										    "type": "drop_item",
										    "id": "diamond",
										    "items": [ { "@": "mymod:inner" } ]
										}"""),
								"mymod:inner", json("""
										{
										    "name": "nested"
										}"""))));
	}

	@Test
	public void nestedFragmentInheritsOuterVariables() {
		assertEquals(
				json("""
						{
						    "post": [ { "items": [ { "count": 5 } ] } ]
						}"""),
				process(
						json("""
								{
								    "post": [ { "@": "mymod:outer", "amount": 5 } ]
								}"""),
						Map.of(
								"mymod:outer", json("""
										{
										    "items": [ { "@": "mymod:inner" } ]
										}"""),
								"mymod:inner", json("""
										{
										    "count": "$amount"
										}"""))));
	}

	@Test
	public void siblingAnchorsReuseSameVariableName() {
		assertEquals(
				json("""
						{
						    "post": [ { "count": 1 }, { "count": 2 } ]
						}"""),
				process(
						json("""
								{
								    "post": [
								        { "@": "mymod:count", "amount": 1 },
								        { "@": "mymod:count", "amount": 2 }
								    ]
								}"""),
						Map.of("mymod:count", json("""
								{
								    "count": "$amount"
								}"""))));
	}

	@Test
	public void duplicateVariableNameRejected() {
		IllegalArgumentException e = assertThrows(
				IllegalArgumentException.class,
				() -> process(
						json("""
								{
								    "post": [ { "@": "mymod:outer", "amount": 1 } ]
								}"""),
						Map.of(
								"mymod:outer", json("""
										{
										    "items": [ { "@": "mymod:inner", "amount": 2 } ]
										}"""),
								"mymod:inner", json("""
										{
										    "count": "$amount"
										}"""))));
		assertTrue(e.getMessage().contains("Duplicate variable"));
	}

	@Test
	public void emptyVariableNameRejected() {
		IllegalArgumentException e = assertThrows(
				IllegalArgumentException.class,
				() -> process(
						json("""
								{
								    "post": [ { "@": "mymod:diamond", "": 1 } ]
								}"""),
						Map.of("mymod:diamond", DIAMOND)));
		assertTrue(e.getMessage().contains("Empty variable name"));
	}

	@Test
	public void unknownFragmentIsLeftUntouched() {
		JsonElement recipe = json("""
				{
				    "post": [ { "@": "mymod:missing" } ]
				}""");
		assertEquals(json("""
				{
				    "post": [ { "@": "mymod:missing" } ]
				}"""), process(recipe, Map.of()));
	}

	@Test
	public void invalidFragmentIdIsLeftUntouched() {
		assertEquals(
				json("""
						{
						    "post": [ { "@": "not a valid id" } ]
						}"""),
				process(
						json("""
								{
								    "post": [ { "@": "not a valid id" } ]
								}"""),
						Map.of()));
	}

	@Test
	public void objectSpreadRequiresObjectFragment() {
		assertThrows(
				IllegalArgumentException.class,
				() -> process(
						json("""
								{
								    "_": { "...@": "mymod:list" }
								}"""),
						Map.of("mymod:list", json("""
								[ 1, 2 ]"""))));
	}

	@Test
	public void arraySpreadRequiresArrayFragment() {
		assertThrows(
				IllegalArgumentException.class,
				() -> process(
						json("""
								{
								    "post": [ { "...@": "mymod:gems" } ]
								}"""),
						Map.of("mymod:gems", GEMS)));
	}

	@Test
	public void rootAnchorIsNotAnAnchor() {
		assertEquals(
				json("""
						{
						    "@": "mymod:diamond",
						    "amount": 3
						}"""),
				process(
						json("""
								{
								    "@": "mymod:diamond",
								    "amount": 3
								}"""),
						Map.of("mymod:diamond", DIAMOND)));
	}

	@Test
	public void fragmentIsDeepCopied() {
		JsonElement fragment = json("""
				{
				    "count": "$amount"
				}""");
		JsonElement first = json("""
				{
				    "post": [ { "@": "mymod:count", "amount": 1 } ]
				}""");
		JsonElement second = json("""
				{
				    "post": [ { "@": "mymod:count", "amount": 2 } ]
				}""");

		assertEquals(json("""
				{
				    "post": [ { "count": 1 } ]
				}"""), process(first, Map.of("mymod:count", fragment)));
		assertEquals(json("""
				{
				    "post": [ { "count": 2 } ]
				}"""), process(second, Map.of("mymod:count", fragment)));
		assertEquals(json("""
				{
				    "count": "$amount"
				}"""), fragment);
	}

	private static JsonElement process(JsonElement recipe, Map<String, JsonElement> fragments) {
		Map<Identifier, JsonElement> fragmentsById = Maps.newHashMap();
		fragments.forEach((id, fragment) -> fragmentsById.put(Identifier.parse(id), fragment));
		JsonFragment.process(recipe, new JsonFragment.Context(fragmentsById::get, Maps.newHashMap()));
		return recipe;
	}

	private static JsonElement json(String json) {
		return JsonParser.parseString(json);
	}
}
