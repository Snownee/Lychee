# Post Action

Post-action is an action to be executed.

You can add post-actions to a Lychee's recipe, and they will be executed after the recipe is successfully matched.

## Basic Format

| Name | Description                                                          | Type / Literal                                                                                     |
| ---- | -------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------- |
| type | type ^optional^{ title="default: &quot;if&quot;" }                   | string                                                                                             |
| if   | contextual conditions ^optional^                                     | [ContextualCondition](contextual-condition.md) \| [ContextualCondition](contextual-condition.md)[] |
| hide | hide this action in JEI/REI/EMI ^optional^{ title="default: false" } | true \| false                                                                                      |
| icon | sprite icon location ^optional^                                      | string                                                                                             |
| name | custom display name in recipe viewers ^optional^                     | string \| TextComponent                                                                            |
|      | additional properties...                                             |                                                                                                    |

If `type` is omitted, the action is parsed as an ["if" action](#if-else-statement). The conditions field accepts `if` (preferred) or its old alias `contextual`.

Action ids use the `minecraft` namespace, so write `"type": "drop_item"` instead of `"type": "lychee:drop_item"`.

## Basic Shorthand Format

Post-actions can be defined using a shorthand string:

===! "YAML"

	```yaml
	<command> [arg1] [arg2] ... [/option1][/option2]
	```

=== "JSON"

	```json
	"<command> [arg1] [arg2] ... [/option1][/option2]"
	```

### Available Options

- `/hide` - Hide this action in JEI/REI/EMI.
- `/<number>` - Add a chance for this action to be executed. For example, `/0.5` = 50% chance. The number must be greater than 0 and less than 1, and can only be used once per action.

Options must follow the action's arguments with no spaces, connected by `/`, for example `"run \"say hi\" /hide/0.5"`.

Only some actions have a dedicated shorthand syntax: `drop`, `place`, `run`, `execute`, `delay`, `set_block`, `move`, `add_item_cooldown`, `copy_component`, `remove_component`. Other actions can be written as just the type id when all of their fields are optional, such as `damage_item`, `prevent_default`, `exit` or `move_towards_face`.

The shorthand syntax does not support item components in brackets, so `drop diamond_sword[damage=1]` will fail. Use the JSON format instead.

## Entity-related Actions

### Drop Item

Spawns an item entity on the ground.

!!! note "Shorthand Format"

    `drop <ItemStack>`

??? note "Format"

    | Name       | Description                                  | Type / Literal      |
    | ---------- | -------------------------------------------- | ------------------- |
    | type       | type                                         | "drop_item"         |
    | id         | the item resource id                         | string (Identifier) |
    | count      | item amount ^optional^{ title="default: 1" } | int (> 0)           |
    | components | item components ^optional^                   | dictionary          |

    The `id` field also accepts the item argument syntax, e.g. `"minecraft:diamond_sword[damage=5]"`. In that case the `components` field must not be specified. `id: "minecraft:air"` is not allowed.

??? example

    Drops a water bottle:

    ===! "YAML"

        ```yaml
        type: drop_item
        id: potion
        components:
          potion_contents:
            potion: minecraft:water
        ```

    === "JSON"

        ```json
        {
            "type": "drop_item",
            "id": "potion",
            "components": {
                "potion_contents": {
                    "potion": "minecraft:water"
                }
            }
        }
        ```

### Drop Experience

Spawns experience orbs.

!!! note "Shorthand Format"

    `drop <amount: int>xp`

??? note "Format"

    | Name | Description | Type / Literal |
    | ---- | ----------- | -------------- |
    | type | type           | "drop_xp"      |
    | xp   | amount (> 0)   | int            |

### Set Falling Block's Block

Sets the block of a falling block entity.

This action is not [repeatable](concepts.md#repeatability).

!!! note "Shorthand Format"

    `set_block <BlockPredicate>`

??? note "Format"

    | Name  | Description         | Type / Literal                                    |
    | ----- | ------------------- | ------------------------------------------------- |
    | type  | type                                                              | "set_block"                                       |
    | block | the block being set ^optional^{ title="default: &quot;*&quot;" }  | [BlockPredicate](general-types.md#blockpredicate) |

## Block-related Actions

### Place Block

Places a block in world.

This action is not [repeatable](concepts.md#repeatability).

!!! note "Shorthand Format"

    `place <BlockPredicate> [<offsetX: int> <offsetY: int> <offsetZ: int>]`

??? note "Format"

    | Name    | Description                                    | Type / Literal                                    |
    | ------- | ---------------------------------------------- | ------------------------------------------------- |
    | type    | type                                           | "place"                                           |
    | block   | the block being placed                         | [BlockPredicate](general-types.md#blockpredicate) |
    | offsetX | offsets to location ^optional^                 | int                                               |
    | offsetY | offsets to location ^optional^                 | int                                               |
    | offsetZ | offsets to location ^optional^                 | int                                               |
    | multi   | see below ^optional^{ title="default: false" } | true \| false                                     |

    The "multi" option serves the following purposes:

    1. Places the corresponding blocks if the block is a multiblock.(e.g., beds, doors, tall flowers)
    2. Triggers some special actions upon placement.(e.g., wither skull summoning, powering redstone repeater)

??? example

    Places a cauldron:

    ===! "YAML"

        ```yaml
        place cauldron
        ```

    === "JSON"

        ```json
        "place cauldron"
        ```

    ===! "YAML"

        ```yaml
        type: place
        block: cauldron
        ```

    === "JSON"

        ```json
        {
            "type": "place",
            "block": "cauldron"
        }
        ```

    Places a waterlogged oak stairs:

    ===! "YAML"

        ```yaml
        place oak_stairs[waterlogged=true]
        ```

    === "JSON"

        ```json
        "place oak_stairs[waterlogged=true]"
        ```

    ===! "YAML"

        ```yaml
        type: place
        block:
          blocks: oak_stairs
          state:
            waterlogged: 'true'
        ```

    === "JSON"

        ```json
        {
            "type": "place",
            "block": {
                "blocks": "oak_stairs",
                "state": {
                    "waterlogged": "true"
                }
            }
        }
        ```

    Destroys current block (place air):

    ===! "YAML"

        ```yaml
        place *
        ```

    === "JSON"

        ```json
        "place *"
        ```

    ===! "YAML"

        ```yaml
        type: place
        block: '*'
        ```

    === "JSON"

        ```json
        {
            "type": "place",
            "block": "*"
        }
        ```

### Cycle State Property

Cycles a property's value in a block-state.

!!! note "Format"

    | Name     | Description                                                | Type / Literal                                    |
    | -------- | ---------------------------------------------------------- | ------------------------------------------------- |
    | type     | type                                                       | "cycle_state_property"                            |
    | block    | only matched block-states will be cycled                   | [BlockPredicate](general-types.md#blockpredicate) |
    | property | the property name                                          | string                                            |
    | offsetX  | offsets to location ^optional^                             | int                                               |
    | offsetY  | offsets to location ^optional^                             | int                                               |
    | offsetZ  | offsets to location ^optional^                             | int                                               |
    | reversed | cycle in reversed order ^optional^{title="default: false"} | true \| false                                     |

### Insert Item

Inserts an item into the item container of the interacted block, such as a chest.

This action is not [repeatable](concepts.md#repeatability).

!!! note "Format"

    | Name         | Description                                                                     | Type / Literal                        |
    | ------------ | ------------------------------------------------------------------------------- | ------------------------------------- |
    | type         | type                                                                            | "insert_item"                         |
    | item         | the item to insert                                                              | [ItemStack](general-types.md#itemstack) |
    | from         | the source slot to take items from                                             | JSON pointer or `default`             |
    | drop_if_fail | drop the items that could not be inserted ^optional^{ title="default: true" }   | true \| false                         |

    Exactly one of `item` and `from` must be specified. When `from` is used, the items are taken from the recipe's input.

### Extract Item

Extracts items from the item container of the interacted block.

This action is not [repeatable](concepts.md#repeatability).

!!! note "Format"

    | Name  | Description                                                          | Type / Literal |
    | ----- | -------------------------------------------------------------------- | -------------- |
    | type  | type                                                                 | "extract_item" |
    | item  | the item predicate to match. e.g. `{"items": "minecraft:diamond"}`   | ItemPredicate  |
    | count | the maximum number of items to extract ^optional^{ title="default: 1" } | int (> 0)   |

    If the container does not have enough matching items, only the available amount is extracted. The extracted items are consumed and will not be dropped.

## Item-related Actions

### Damage Item

Consumes the item's durability.

This action is not [repeatable](concepts.md#repeatability).

!!! note "Shorthand Format"

    `damage_item`

??? note "Format"

    | Name   | Description                                           | Type / Literal                              |
    | ------ | ----------------------------------------------------- | ------------------------------------------- |
    | type   | type                                                  | "damage_item"                               |
    | damage | damage ^optional^{ title="default: 1" }               | int                                         |
    | target | target items ^optional^{ title="default: &quot;default&quot;" } | JSON pointer or `default`         |

### Set Item

Replaces the input items with the given item. The original items are consumed and the output items are put back into the same slots. If the output does not fit, the leftovers are given to the player or dropped on the ground.

This action is [repeatable](concepts.md#repeatability). The amount of consumed and produced items is multiplied by the repeat count.

!!! note "Format"

    | Name       | Description                                          | Type / Literal                        |
    | ---------- | ---------------------------------------------------- | ------------------------------------- |
    | type       | type                                                 | "set_item"                            |
    | target     | target items ^optional^{ title="default: &quot;/item_in&quot;" } | JSON pointer or `default`  |
    | id         | the item resource id                                 | string (Identifier)                   |
    | count      | item amount ^optional^{ title="default: 1" }         | int (> 0)                             |
    | components | item components ^optional^                           | dictionary                            |

    Use `"id": "minecraft:air"` to clear the target slot. The action is hidden in recipe viewers when set to air.

??? example

    Replaces the input diamond with a golden apple:

    ===! "YAML"

        ```yaml
        type: set_item
        id: golden_apple
        ```

    === "JSON"

        ```json
        {
            "type": "set_item",
            "id": "golden_apple"
        }
        ```

### Add Item Cooldown

Adds item cooldown to an item, just like the cooldown when you use an ender pearl.

!!! note "Shorthand Format"

    `add_item_cooldown <seconds: number>`

??? note "Format"

    | Name | Description                                                                              | Type / Literal      |
    | ---- | ---------------------------------------------------------------------------------------- | ------------------- |
    | type | type                                                                                     | "add_item_cooldown" |
    | s    | seconds (must be greater than 0)                                                         | number              |
    | item | the item resource id ^optional^{ title="default: the first input item of the recipe" }  | string (Identifier) |

    The cooldown duration is `s × 20 × repeat count` ticks.

### Copy Component

Copies an item's component to another item. For example, you can copy custom NBT data from the input item to the output item.

This action is not [repeatable](concepts.md#repeatability).

!!! note "Shorthand Format"

    `copy_component <component: string>`

!!! note "Format"

    | Name      | Description                                                              | Type / Literal                              |
    | --------- | ------------------------------------------------------------------------ | ------------------------------------------- |
    | type      | type                                                                     | "copy_component"                            |
    | component | the component id to be copied, or "\*" for all components                | string \| string[]                          |
    | source    | the source item ^optional^ { title="default: &quot;/item_in/0&quot;" }   | JSON pointer or `default`                   |
    | target    | the target item ^optional^ { title="default: &quot;/item_out&quot;" }    | JSON pointer or `default`                   |

    The shorthand format can only read unquoted words without `:` or `*`, so only components in the `minecraft` namespace can be used with it. Use the JSON format for other components or `*`.

### Remove Component

Removes an item's component.

This action is not [repeatable](concepts.md#repeatability).

!!! note "Shorthand Format"

    `remove_component <component: string>`

!!! note "Format"

    | Name      | Description                                                              | Type / Literal                              |
    | --------- | ------------------------------------------------------------------------ | ------------------------------------------- |
    | type      | type                                                                     | "remove_component"                          |
    | component | the component id to be removed, or "\*" for all components               | string \| string[]                          |
    | target    | the target item ^optional^ { title="default: &quot;/item_out&quot;" }    | JSON pointer or `default`                   |

    The shorthand format can only read unquoted words without `:` or `*`, so only components in the `minecraft` namespace can be used with it. Use the JSON format for other components or `*`.

### Copy Durability

Copies durability from one item to another based on the durability percentage.

This action is not [repeatable](concepts.md#repeatability).

!!! note "Format"

    | Name   | Description                                                                                                                                                                           | Type / Literal                              |
    | ------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------- |
    | type   | type                                                                                                                                                                                  | "copy_durability"                           |
    | source | the source item ^optional^ { title="default: &quot;/item_in/0&quot;" }                                                                                                                | JSON pointer or `default`                   |
    | target | the target item ^optional^ { title="default: &quot;/item_out&quot;" }                                                                                                                 | JSON pointer or `default`                   |
    | bonus  | extra durability factor, in range -1 to 999. For example, if the source item has 50% durability and the bonus factor is -0.5, the target item will have 25% durability. ^optional^ { title="default: 0" } | number                                      |

## Control Flow Actions

### Prevent Default Behavior

Prevents default behavior and do nothing. The default behaviors are explained on the recipes page.

!!! note "Shorthand Format"

    `prevent_default`

??? note "Format"

    | Name | Description | Type / Literal    |
    | ---- | ----------- | ----------------- |
    | type | type        | "prevent_default" |

### Delay

Waits for several seconds, then execute the following actions.

!!! note "Shorthand Format"

    `delay <seconds: number>`

??? note "Format"

    | Name | Description | Type / Literal |
    | ---- | ----------- | -------------- |
    | type | type                       | "delay"        |
    | s    | seconds (must be > 0)      | number         |

!!! note

    After the delay, some context will lose. For example, if the player leaves the game while delaying, you can't hurt the player after this delay.

### Exit

Stops executing the following actions.

!!! note "Shorthand Format"

    `exit`

??? note "Format"

    | Name | Description | Type / Literal |
    | ---- | ----------- | -------------- |
    | type | type        | "exit"         |

### Random

Randomly selects entries from an action list to apply. Similar to loot table.

!!! note "Format"

    | Name         | Description                                                    | Type / Literal                          |
    | ------------ | -------------------------------------------------------------- | --------------------------------------- |
    | type         | type                                                           | "random"                                |
    | rolls        | specifies the number of rolls on the pool ^optional^{ title="default: 1" } | [IntBounds](general-types.md#intbounds) |
    | entries      | a non-empty list of actions that can be applied                | WeightedPostAction[]                    |
    | empty_weight | ^optional^{ title="default: 0" }                               | int                                     |

    The format of `WeightedPostAction` is just like a normal PostAction, but you can add a `weight` entry to it to decide how often this action is chosen out of all the actions. The weight must be a positive integer and defaults to 1.

    Entries whose conditions are not met are removed from the pool before selecting, and the remaining weights are normalized again.

??? example

    ===! "YAML"

        ```yaml
        type: random
        rolls:
          min: 3
          max: 5
        entries:
        - type: drop_item
          id: gold_ingot
          if:
            type: weather
            weather: rain
        - type: drop_item
          id: ender_pearl
        - weight: 2
          type: drop_item
          id: dirt
        ```

    === "JSON"

        ```json
        {
            "type": "random",
            "rolls": {
                "min": 3,
                "max": 5
            },
            "entries": [
                {
                    "type": "drop_item",
                    "id": "gold_ingot",
                    "if": {
                        "type": "weather",
                        "weather": "rain"
                    }
                },
                {
                    "type": "drop_item",
                    "id": "ender_pearl"
                },
                {
                    "weight": 2,
                    "type": "drop_item",
                    "id": "dirt"
                }
            ]
        }
        ```

### If-Else Statement

Executes a list of actions if the contextual conditions are met or not.

!!! note "Format"

    | Name | Description                                                               | Type / Literal                                                 |
    | ---- | ------------------------------------------------------------------------- | -------------------------------------------------------------- |
    | type | type ^optional^                                                           | "if"                                                           |
    | then | a list of actions to be executed if the conditions are met ^optional^     | [PostAction](post-action.md) \| [PostAction](post-action.md)[] |
    | else | a list of actions to be executed if the conditions are not met ^optional^ | [PostAction](post-action.md) \| [PostAction](post-action.md)[] |

    `then` and `else` cannot both be empty. When `type` is omitted, the action is parsed as an `if` action, so the conditions can be placed directly in the action object.

## Position Anchor Actions

### Move

Moves the anchored position in the context.

!!! note "Shorthand Format"

    `move <x: number> <y: number> <z: number>`

??? note "Format"

    | Name   | Description                    | Type / Literal |
    | ------ | ------------------------------ | -------------- |
    | type   | type                           | "move"         |
    | offset | the distance to move           | number\[3]     |
    | with   | block property name ^optional^ | string         |

    You can use `with` to rotate the offset according to a block property of the current block. It must be a property whose values are directions (e.g. `facing`). When `with` is set, the offset will be rotated from "up".

### Move towards Face

Moves the anchored position in the context towards the direction that being interacted. Only works for interaction
recipes.

!!! note "Format"

    | Name   | Description                             | Type / Literal      |
    | ------ | --------------------------------------- | ------------------- |
    | type   | type                                    | "move_towards_face" |
    | factor | factor ^optional^{ title="default: 1" } | number              |

## Miscellaneous Actions

### Execute Command

Executes a command.

!!! note "Shorthand Format"

    `run "<command: string>"` or `execute "<command: string>"`

??? note "Format"

    | Name    | Description                                                              | Type / Literal |
    | ------- | ------------------------------------------------------------------------ | -------------- |
    | type    | type                                                                     | "execute"      |
    | command | the command to run                                                       | string         |
    | repeat  | execute commands by repetition count ^optional^{ title="default: true" } | true \| false  |

    The shorthand format always uses `repeat: false`, so the command is executed only once no matter how many times the recipe repeats.

??? example

    Spawns particles:

    ===! "YAML"

        ```yaml
        run "particle minecraft:angry_villager ~ ~1 ~ 1 1 1 0 20" /hide
        ```

    === "JSON"

        ```json
        "run \"particle minecraft:angry_villager ~ ~1 ~ 1 1 1 0 20\" /hide"
        ```

    ===! "YAML"

        ```yaml
        type: execute
        command: particle minecraft:angry_villager ~ ~1 ~ 1 1 1 0 20
        hide: true
        ```

    === "JSON"

        ```json
        {
            "type": "execute",
            "command": "particle minecraft:angry_villager ~ ~1 ~ 1 1 1 0 20",
            "hide": true
        }
        ```

    For how to use `particle` command, please read the [wiki](https://minecraft.wiki/w/Commands/particle).

### Create Explosion

Creates an explosion at where the interaction occurs.

The explosion radius and knockback multiplier can be a simple number, or a [LevelBasedValue](https://minecraft.wiki/w/Enchantment_definition#Value_effects) whose level is the repeat count. The default radius is 4 per repeat count.

!!! note "Format"

    | Name                | Description                                                                                                   | Type / Literal                                   |
    | ------------------- | ------------------------------------------------------------------------------------------------------------- | ------------------------------------------------ |
    | type                | type                                                                                                          | "explode"                                        |
    | offset              | offsets to location ^optional^{ title="default: [0, 0, 0]" }                                                 | number\[3]                                       |
    | radius              | the base radius of the explosion ^optional^{ title="default: 4 per repeat count" }                            | number \| LevelBasedValue                        |
    | create_fire         | set fire. `fire` is accepted as an alias ^optional^{ title="default: false" }                                 | true \| false                                    |
    | block_interaction   | how the explosion interacts with blocks ^optional^{ title="default: &quot;block&quot;" }                      | "none" \| "block" \| "mob" \| "tnt" \| "trigger" |
    | attribute_to_entity | attribute the explosion to the interacting entity ^optional^{ title="default: true" }                         | true \| false                                    |
    | damage_type         | the damage type of the explosion ^optional^                                                                   | string (Identifier)                              |
    | knockback_multiplier | the knockback multiplier ^optional^                                                                          | LevelBasedValue                                  |
    | immune_blocks       | blocks that are immune to the explosion ^optional^                                                            | string \| string[]                               |
    | small_particle      | the particle of a small explosion ^optional^{ title="default: &quot;explosion&quot;" }                        | string (Identifier)                              |
    | large_particle      | the particle of a large explosion ^optional^{ title="default: &quot;explosion_emitter&quot;" }                | string (Identifier)                              |
    | block_particles     | the particles spawned on destroyed blocks ^optional^. each entry has `data` (explosion particle info) and `weight` | object[]                              |
    | sound               | the explosion sound ^optional^{ title="default: &quot;minecraft:entity.generic.explode&quot;" }               | string (Identifier)                              |

??? example

    ===! "YAML"

        ```yaml
        type: explode
        offset:
        - 0
        - -1
        - 0
        radius:
          type: minecraft:linear
          base: 4
          per_level_above_first: 0.5
        create_fire: true
        block_interaction: block
        attribute_to_entity: false
        damage_type: minecraft:player_attack
        immune_blocks: '#minecraft:impermeable'
        ```

    === "JSON"

        ```json
        {
            "type": "explode",
            "offset": [0, -1, 0],
            "radius": {
                "type": "minecraft:linear",
                "base": 4,
                "per_level_above_first": 0.5
            },
            "create_fire": true,
            "block_interaction": "block",
            "attribute_to_entity": false,
            "damage_type": "minecraft:player_attack",
            "immune_blocks": "#minecraft:impermeable"
        }
        ```

### Set Falling Anvil Damage Chance

This action can only be used in the [Block Crushing](recipe.md#block-crushing) recipe. The default damage chance depends
on the falling height.

!!! note "Format"

    | Name   | Description            | Type / Literal        |
    | ------ | ---------------------- | --------------------- |
    | type   | type                   | "anvil_damage_chance" |
    | chance | chance between 0 and 1 | number                |

### Custom Action

An action whose behavior is defined by KubeJS. See [KubeJS Integration](kubejs.md#custom-action).

!!! note "Format"

    | Name           | Description                                                            | Type / Literal |
    | -------------- | ---------------------------------------------------------------------- | -------------- |
    | type           | type                                                                   | "custom"       |
    | id             | the custom action id                                                   | string         |
    | data           | custom properties ^optional^{ title="default: {}" }                    | dictionary     |
    | repeatable     | whether this action can be bulk-processed ^optional^{ title="default: true" } | true \| false |
    | preventSync    | do not sync this action to the client ^optional^{ title="default: false" } | true \| false |
    | allowClientRun | allow this action to run on the client side ^optional^{ title="default: true" } | true \| false |
    