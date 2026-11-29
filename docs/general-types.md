# General Types

## Ingredient

An ingredient is a predicate of ItemStack.

!!! note "Shorthand Format"

    Checks if item id matches:

    `<item_id>`

    Checks if item has the tag:

    `#<item_tag>`

??? note "Format"

    An ingredient can be an item id:

    ===! "YAML"

        ```yaml
        minecraft:stone
        ```

    === "JSON"

        ```json
        "minecraft:stone"
        ```

    An array of item ids:

    ===! "YAML"

        ```yaml
        - minecraft:stone
        - minecraft:dirt
        ```

    === "JSON"

        ```json
        ["minecraft:stone", "minecraft:dirt"]
        ```

    Or an item tag:

    ===! "YAML"

        ```yaml
        '#minecraft:logs'
        ```

    === "JSON"

        ```json
        "#minecraft:logs"
        ```

    A tag can also be mixed with item ids in an array:

    ===! "YAML"

        ```yaml
        - minecraft:stone
        - '#minecraft:logs'
        ```

    === "JSON"

        ```json
        ["minecraft:stone", "#minecraft:logs"]
        ```

    If you want to specify a modded item or tag, you need to write down the namespace at start, for example "namespace:name"

    ### Custom Ingredients

    Custom ingredient created by modders:

    === "NeoForge"

        | Name                     | Description              | Type / Literal |
        | ------------------------ | ------------------------ | -------------- |
        | neoforge:ingredient_type | ingredient type          | string         |
        |                          | additional properties... |                |

        You can use NeoForge's built-in ingredient types to check item components or combine several ingredients into one compound ingredient: [Documentation](https://docs.neoforged.net/docs/resources/server/recipes/ingredients)

    === "Fabric"

        | Name        | Description              | Type / Literal |
        | ----------- | ------------------------ | -------------- |
        | fabric:type | ingredient type          | string         |
        |             | additional properties... |                |

        You can use Fabric's built-in ingredient types to check item components or combine several ingredients into one compound ingredient: [Documentation](https://wiki.fabricmc.net/documentation:fabric_recipe_api)

## SizedIngredient

A SizedIngredient is an ingredient with a count.

!!! note "Shorthand Format"

    Checks if item id matches:

    `<item_id>`(single item) or `<count>x <item_id>`(multiple items)

    Checks if item has the tag:

    `#<item_tag>`(single item) or `<count>x #<item_tag>`(multiple items)

!!! note "Shorthand Object Format"

    All `Ingredient`s can be parsed as `SizedIngredient`s with a count of 1.

??? note "Format"

    | Name       | Description                                 | Type / Literal   |
    | ---------- | ------------------------------------------- | ---------------- |
    | ingredient | the ingredient                              | string \| object |
    | count      | item count ^optional^{ title="default: 1" } | int              |

## BlockPredicate

A BlockPredicate is a predicate of an in-world block. It can also be used to represent the first possible block that matches this predicate.

!!! note "Shorthand Format"

    Matches all blocks:

    `*`

    Checks if block id matches:

    `<block_id>` or `<block_id>[<property>=<value>, ...]` or `<block_id>{<nbt>}`

    Checks if block has the tag:

    `#<block_tag>` or `#<block_tag>[<property>=<value>, ...]` or `#<block_tag>{<nbt>}`

??? note "Format"

    A BlockPredicate can be either a simple string or a dictionary:

    | Name       | Description                                                                             | Type / Literal                                        |
    | ---------- | --------------------------------------------------------------------------------------- | ----------------------------------------------------- |
    | blocks     | one or more block(s) (an ID, or a tag with `#`, or an array containing IDs). ^optional^ | string \| string[]                                    |
    | nbt        | the block entity nbt ^optional^                                                         | string                                                |
    | state      | a map of block property names to values ^optional^                                      | [StatePropertiesPredicate](#statepropertiespredicate) |
    | components | exact block entity component values ^optional^                                          | dictionary                                            |
    | predicates | block entity component predicates ^optional^                                            | dictionary                                            |

??? example

    ===! "YAML"

        ```yaml
        minecraft:oak_log[axis=y]
        ```

    === "JSON"

        ```json
        "minecraft:oak_log[axis=y]"
        ```

    ===! "YAML"

        ```yaml
        '#wooden_stairs'
        ```

    === "JSON"

        ```json
        "#wooden_stairs"
        ```

    ===! "YAML"

        ```yaml
        blocks: tconstruct:seared_lantern
        nbt: '{"tank":{"FluidName":"thermal:tree_oil","Amount":50}}'
        ```

    === "JSON"

        ```json
        {
            "blocks": "tconstruct:seared_lantern",
            "nbt": "{\"tank\":{\"FluidName\":\"thermal:tree_oil\",\"Amount\":50}}"
        }
        ```

## StatePropertiesPredicate

A StatePropertiesPredicate is a constraint on the properties of a block state. Note that Lychee's BlockPredicate uses this type for its `state` field.

!!! note "Format"

    | Name  | Description                           | Type / Literal |
    | ----- | ------------------------------------- | -------------- |
    | *key* | block property key and value pair     | string         |
    | *key* | block property key with ranged number | dictionary     |
    | - min | minimum value                         | string         |
    | - max | maximum value                         | string         |

??? example

    Matches water source block:

    ===! "YAML"

        ```yaml
        blocks: water
        state:
          level: '0'
        ```

    === "JSON"

        ```json
        {
            "blocks": "water",
            "state": {
                "level": "0"
            }
        }
        ```

## IntBounds

Describes a inclusive range for integers.

!!! note "Format"

    | Name | Description                                            | Type / Literal |
    | ---- | ------------------------------------------------------ | -------------- |
    | min  | minimum value ^optional^{ title="default: -infinity" } | int            |
    | max  | maximum value ^optional^{ title="default: +infinity" } | int            |

    IntBounds is a friendly name of the vanilla `MinMaxBounds.Ints`. `min` must not be greater than `max`. IntBounds can also be a simple `int` to represent [n, n].

## DoubleBounds

Describes a inclusive range for doubles.

!!! note "Format"

    | Name | Description                                            | Type / Literal |
    | ---- | ------------------------------------------------------ | -------------- |
    | min  | minimum value ^optional^{ title="default: -infinity" } | number         |
    | max  | maximum value ^optional^{ title="default: +infinity" } | number         |

    DoubleBounds is a friendly name of the vanilla `MinMaxBounds.Doubles`. `min` must not be greater than `max`. DoubleBounds can also be a simple `number` to represent [n, n].

## ItemStack

An ItemStack is an item with its count and components.

!!! note "Shorthand Format"

    `<item_id>`(single item) or `<count>x <item_id>`(multiple items)

??? note "Format"

    | Name       | Description                                  | Type / Literal      |
    | ---------- | -------------------------------------------- | ------------------- |
    | id         | the item resource id                         | string (Identifier) |
    | count      | item amount ^optional^{ title="default: 1" } | int (> 0)           |
    | components | item components ^optional^                   | dictionary          |

    The `id` field also accepts the item argument syntax, e.g. `"3x diamond"` or `"diamond[item_name=ComponentTest]"`. In that case the `components` field must not be specified.

??? example

    ===! "YAML"

        ```yaml
        3x diamond
        ```

    === "JSON"

        ```json
        "3x diamond"
        ```

    ===! "YAML"

        ```yaml
        id: diamond
        count: 3
        components:
          item_name: ComponentTest
        ```

    === "JSON"

        ```json
        {
            "id": "diamond",
            "count": 3,
            "components": {
                "item_name": "ComponentTest"
            }
        }
        ```

    The `id` field can also include components in the item argument syntax:

    ===! "YAML"

        ```yaml
        id: diamond[item_name=ComponentTest]
        count: 3
        ```

    === "JSON"

        ```json
        {
            "id": "diamond[item_name=ComponentTest]",
            "count": 3
        }
        ```

## JsonPointer

JsonPointer is a string syntax for identifying a specific value within a JSON. But the only thing you need to know is you should separate the path to the target with `/`.

!!! example

    ===! "YAML"

        ```yaml
        /path/to/the/target
        ```

    === "JSON"

        ```json
        "/path/to/the/target"
        ```
