# UI Customization

_Since 6.3_

These are 3 special recipe types that are used to customize the UI in JEI/REI/EMI from the server side.

Currently, modifying elements is not supported for anvil crafting and shaped crafting recipe.

- Category metadata allows you to modify the elements and properties of a category.
- Category modifier allows you to modify the elements in the specific recipes of a category.
- Blank recipe allows you to display something from scratch along with category modifiers.

The category id format is usually `<recipe type id>/<group id namespace>/<group id path>`. Specifically, the block clicking recipe uses block interacting recipe's recipe type id. The category and recipe matchers are regular expressions that must match the whole id.

If the group id is not specified, it will be set to `minecraft:default`, which makes the category id look like `lychee:<type>/minecraft/default`. Recipes with the same category id will be grouped together in JEI/REI/EMI.

The elements are split into many sections. You can add new elements by using any new name, or replace the existing elements by using the existing name. Replacing the existing elements with an empty array will remove that section.

## Category Metadata

!!! note "Format"

    | Name           | Description                                                 | Type / Literal                                                                                                                                                                                                           |
    | -------------- | ----------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
    | type           | type                                                        | "lychee:category_metadata"                                                                                                                                                                                               |
    | sort_order     | sort order ^optional^{ title="default: 0" }                 | int                                                                                                                                                                                                                      |
    | category       | category id matcher                                         | [RegExPattern](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/regex/Pattern.html) \| [RegExPattern](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/regex/Pattern.html)[] |
    | elements       | UI elements ^optional^                                      | dictionary&lt;string, [UIElement](ui-element.md)[]>                                                                                                                                                                      |
    | icon           | category icon ^optional^                                    | [UIElement](ui-element.md)                                                                                                                                                                                               |
    | render_default | render default elements ^optional^{ title="default: true" } | true \| false                                                                                                                                                                                                            |
    | size           | base panel size ^optional^                                  | int\[1] \| int\[2]                                                                                                                                                                                                       |
    | workstation    | workstations ^optional^                                     | [Ingredient](general-types.md#ingredient) \| [Ingredient](general-types.md#ingredient)[]                                                                                                                                 |

Only one category metadata can take effect. If multiple category metadata are matched, the one with the lowest sort order will be used.

## Category Modifier

!!! note "Format"

    | Name           | Description                                                 | Type / Literal                                                                                                                                                                                                           |
    | -------------- | ----------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
    | type           | type                                                        | "lychee:category_modifier"                                                                                                                                                                                               |
    | sort_order     | sort order ^optional^{ title="default: 0" }                 | int                                                                                                                                                                                                                      |
    | category       | category id matcher                                         | [RegExPattern](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/regex/Pattern.html) \| [RegExPattern](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/regex/Pattern.html)[] |
    | recipe         | recipe id matcher                                           | [RegExPattern](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/regex/Pattern.html) \| [RegExPattern](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/regex/Pattern.html)[] |
    | elements       | UI elements ^optional^                                      | dictionary&lt;string, [UIElement](ui-element.md)[]>                                                                                                                                                                      |
    | render_default | render default elements ^optional^{ title="default: true" } | true \| false                                                                                                                                                                                                            |

Multiple category modifiers can take effect on one recipe. Modifier with greater sort order will replace the previous element member if their key is the same.

!!! note

    When the effective `render_default` is false, custom elements placed under a built-in section name are skipped as well. Write `render_default: true` on a matching modifier to keep them.

## Blank Recipe

!!! note "Format"

    | Name    | Description            | Type / Literal                                                                                               |
    | ------- | ---------------------- | ------------------------------------------------------------------------------------------------------------ |
    | type    | type                   | "lychee:blank"                                                                                               |
    | item_in | ingredients ^optional^ | [SizedIngredient](general-types.md#sizedingredient) \| [SizedIngredient](general-types.md#sizedingredient)[] |

    A blank recipe also supports all the common recipe properties, such as `group`, `if`, `post`, `ghost` and `max_repeats`. Use `group` to decide which category it belongs to.

## Built-in Section Names

### `lychee:block_interacting`

`ingredient_group`, `action_group`, `info`, `consume_block_in`, `block_in`, `method`

### `lychee:item_inside`

`ingredient_group`, `action_group`, `info`, `consume_block_in`, `block_in`, `method`, `time`

### `lychee:item_burning`

`ingredient_group`, `action_group`, `info`, `consume_block_in`, `block_in`, `method`

### `lychee:block_exploding`

`ingredient_group`, `action_group`, `info`, `consume_block_in`, `block_in`, `method`

### `lychee:block_crushing`

`ingredient_group`, `action_group`, `info`, `consume_block_in`, `falling_block`, `landing_block`

### `lychee:dripstone_dripping`

`action_group`, `info`, `consume_block_in`, `source_block`, `dripstone_block`, `target_block`

### `lychee:item_exploding`

`ingredient_group`, `action_group`, `info`, `tnt`, `icon`

The `icon` section is registered but hidden by default. Overriding it has no visible effect.

### `lychee:sculk_spreading`

`ingredient_group`, `action_group`, `info`, `consume_block_in`, `block_in`, `method`

### `lychee:lightning_channeling`

`ingredient_group`, `action_group`, `info`, `lightning_bolt`, `lightning_rod`, `icon`

The `icon` section is registered but hidden by default. Overriding it has no visible effect.

### `lychee:blank`

`ingredient_group`, `action_group`
