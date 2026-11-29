# Contextual Condition

Unlike NeoForge's recipe condition, or Fabric's resource condition, contextual condition will be tested during the crafting (or "interaction" you name it). Thus you can achieve more complex goals. For example, limit the crafting only happening in the specific biome or structure.

Contextual condition can be applied to a recipe, or a single result (aka Post Action) in a recipe.

## Basic Format

| Name        | Description                                                         | Type / Literal |
| ----------- | ------------------------------------------------------------------- | -------------- |
| type        | type                                                                | string         |
| secret      | displays as "???" in player's tooltip ^optional^                    | true \| false  |
| description | overrides the default description ^optional^                        | TextComponent  |
|             | additional properties...                                            |                |

!!! note

    If a condition is a secret, it is still visible to players by using some technical approach.

## Built-in Conditions

### Inverted

Inverts another condition.

!!! note "Format"

    | Name       | Description | Type / Literal                               |
    | ---------- | ----------- | -------------------------------------------- |
    | type       | type        | "not"                                        |
    | contextual | condition   | [ContextualCondition](#contextual-condition) |

### True for Any

Checks if any of the wrapped conditions is passed.

!!! note "Format"

    | Name       | Description | Type / Literal                                 |
    | ---------- | ----------- | ---------------------------------------------- |
    | type       | type        | "or"                                           |
    | contextual | conditions  | [ContextualCondition](#contextual-condition)[] |

### True for All

Checks if all the wrapped conditions are passed.

!!! note "Format"

    | Name       | Description | Type / Literal                                 |
    | ---------- | ----------- | ---------------------------------------------- |
    | type       | type        | "and"                                          |
    | contextual | conditions  | [ContextualCondition](#contextual-condition)[] |

### Random Chance

Generates a random number between 0.0 and 1.0, and checks if it is less than a specified value.

!!! note "Format"

    | Name   | Description                                         | Type / Literal |
    | ------ | --------------------------------------------------- | -------------- |
    | type   | type                                                | "chance"       |
    | chance | success rate as a number between 0 and 1 (exclusive) | number         |

??? example

    ===! "YAML"

        ```yaml
        type: chance
        chance: 0.5
        ```

    === "JSON"

        ```json
        {
            "type": "chance",
            "chance": 0.5
        }
        ```

### Location Check

Checks if a `location_check` predicate is passed.

!!! note "Format"

    | Name      | Description                    | Type / Literal                                                                                             |
    | --------- | ------------------------------ | ---------------------------------------------------------------------------------------------------------- |
    | type      | type                           | "location"                                                                                                 |
    | offsetX   | offsets to location ^optional^ | int                                                                                                        |
    | offsetY   | offsets to location ^optional^ | int                                                                                                        |
    | offsetZ   | offsets to location ^optional^ | int                                                                                                        |
    | predicate | location predicate ^optional^  | [LocationPredicate](https://minecraft.wiki/w/Advancement/Conditions/location?direction=next&oldid=3215528) |

    If `predicate` is omitted, the condition always passes and only the offset takes effect.

??? example

    ===! "YAML"

        ```yaml
        type: location
        predicate:
          dimension: the_end
          position:
            x:
              min: -100
              max: 100
        ```

    === "JSON"

        ```json
        {
            "type": "location",
            "predicate": {
                "dimension": "the_end",
                "position": {
                    "x": {
                        "min": -100,
                        "max": 100
                    }
                }
            }
        }
        ```

    Description: Checks if the location is in The End, and X position is between -100 and 100.

    ===! "YAML"

        ```yaml
        type: location
        predicate:
          biomes: '#is_ocean'
          can_see_sky: true
        ```

    === "JSON"

        ```json
        {
            "type": "location",
            "predicate": {
                "biomes": "#is_ocean",
                "can_see_sky": true
            }
        }
        ```

    Description: Checks if the location is in the ocean and can see the sky.

!!! note

    Fluid state predicate is supported when the condition is tested on the server side. However, it cannot be previewed in the recipe viewer's tooltip on the client side, so it is displayed as unknown there.

### Item Cooldown Check

Checks if an item is off cooldown, just like the cooldown when you use an ender pearl.

!!! note "Format"

    | Name | Description          | Type / Literal         |
    | ---- | -------------------- | ---------------------- |
    | type | type                 | "is_off_item_cooldown" |
    | item | the item resource id | string (Identifier)    |

### Weather Check

Checks weather.

!!! note "Format"

    | Name    | Description | Type / Literal                 |
    | ------- | ----------- | ------------------------------ |
    | type    | type        | "weather"                      |
    | weather | weather     | "clear" \| "rain" \| "thunder" |

### Difficulty Check

Checks if world is in any of the listed difficulties.

!!! note "Format"

    | Name       | Description | Type / Literal     |
    | ---------- | ----------- | ------------------ |
    | type       | type        | "difficulty"       |
    | difficulty | difficulty  | string \| string[] |

??? example

    ===! "YAML"

        ```yaml
        type: difficulty
        difficulty:
        - peaceful
        - easy
        ```

    === "JSON"

        ```json
        {
            "type": "difficulty",
            "difficulty": [
                "peaceful",
                "easy"
            ]
        }
        ```

    Description: Recipe or post action only works when difficulty is peaceful or easy.

### Time Check

Compares the current total tick count of a world clock against given values.

!!! note "Format"

    | Name   | Description                                                                            | Type / Literal                          |
    | ------ | -------------------------------------------------------------------------------------- | --------------------------------------- |
    | type   | type                                                                                   | "time"                                  |
    | clock  | [world clock](https://minecraft.wiki/w/World_Clock) id. in most cases, use "overworld" | string                                  |
    | value  | the time range. both bounds are required and must be constants                         | int \| [IntBounds](general-types.md#intbounds) |
    | period | the time is taken modulo this value ^optional^                                         | long                                    |

    Only constant bounds are supported. Ranges with a single bound or random number providers will fail to parse. In most cases, available clocks are "overworld" and "the_end".

??? example

    ===! "YAML"

        ```yaml
        type: time
        clock: overworld
        value:
          min: 0
          max: 20
        period: 40
        ```

    === "JSON"

        ```json
        {
            "type": "time",
            "clock": "overworld",
            "value": {
                "min": 0,
                "max": 20
            },
            "period": 40
        }
        ```

    Description: Recipe works every other second.

### Command Check

Executes a command and see if the range matches the return value.

!!! note "Format"

    | Name    | Description                                     | Type / Literal                          |
    | ------- | ----------------------------------------------- | --------------------------------------- |
    | type    | type                                            | "execute"                               |
    | command | the command to run                              | string                                  |
    | value   | the range ^optional^{ title="default: [1,+∞)" } | [IntBounds](general-types.md#intbounds) |

### Fall Distance Check

Checks entity fall distance. Mainly for block crushing recipes.

!!! note "Format"

    | Name  | Description | Type / Literal                                |
    | ----- | ----------- | --------------------------------------------- |
    | type  | type        | "fall_distance"                               |
    | range | the range   | [DoubleBounds](general-types.md#doublebounds) |

### Entity Health Check

Checks if entity's is in a range.

!!! note "Format"

    | Name  | Description | Type / Literal                                |
    | ----- | ----------- | --------------------------------------------- |
    | type  | type        | "entity_health"                               |
    | range | the range   | [DoubleBounds](general-types.md#doublebounds) |

??? example

    ===! "YAML"

        ```yaml
        type: lychee:block_interacting
        item_in: shears
        block_in: pumpkin
        contextual:
          type: entity_health
          range:
            min: 2.1
        post:
        - type: prevent_default
        - type: execute
          command: damage @s 2
        ```

    === "JSON"

        ```json
        {
            "type": "lychee:block_interacting",
            "item_in": "shears",
            "block_in": "pumpkin",
            "contextual": {
                "type": "entity_health",
                "range": {
                    "min": 2.1
                }
            },
            "post": [
                {
                    "type": "prevent_default"
                },
                {
                    "type": "execute",
                    "command": "damage @s 2"
                }
            ]
        }
        ```

### Requires Entity Crouching

Checks if entity is crouching/sneaking.

!!! note "Format"

    | Name | Description | Type / Literal |
    | ---- | ----------- | -------------- |
    | type | type        | "is_sneaking"  |

### Direction Check

Checks the direction that being interacted. Only works for interaction recipes.

!!! note "Format"

    | Name      | Description | Type / Literal |
    | --------- | ----------- | -------------- |
    | type      | type        | "direction"    |
    | direction | direction   | string         |

    Allowed value for "direction": "up", "down", "north", "south", "east", "west", "sides", "forward", "axis"

    "sides" matches all horizontal directions. "forward" and "axis" compare the direction with the interacted block's facing/axis property.

    This condition only works in interaction recipes ("lychee:block_interacting" and "lychee:block_clicking"). It always fails in other recipe types.

### Parameter Check

Checks if a parameter exists in the context.

!!! note "Format"

    | Name   | Description                                                                                         | Type / Literal |
    | ------ | --------------------------------------------------------------------------------------------------- | -------------- |
    | type   | type                                                                                                | "param"        |
    | key    | parameter name                                                                                      | string         |
    | loot   | loot parameter name ^optional^                                                                      | string         |
    | create | create the parameter if it can be created from other parameters ^optional^{ title="default: true" } | true \| false  |

    `loot` can only be used when `key` is "loot_params".

??? example

    ===! "YAML"

        ```yaml
        type: param
        key: loot_params
        loot: origin
        ```

    === "JSON"

        ```json
        {
            "type": "param",
            "key": "loot_params",
            "loot": "origin"
        }
        ```

    Description: Checks if we can know the location from the context.

### Sky Darkness Check

Checks the sky darken level.

!!! note "Format"

    | Name              | Description                                                                    | Type / Literal                          |
    | ----------------- | ------------------------------------------------------------------------------ | --------------------------------------- |
    | type              | type                                                                           | "sky_darken"                            |
    | value             | value (0–11)                                                                   | [IntBounds](general-types.md#intbounds) |
    | require_sky_light | requires the dimension to have sky light ^optional^{ title="default: false" }  | true \| false                           |

### Custom Condition

A condition whose behavior is defined by KubeJS. See [KubeJS Integration](kubejs.md#custom-condition).

!!! note "Format"

    | Name | Description                              | Type / Literal |
    | ---- | ---------------------------------------- | -------------- |
    | type | type                                     | "custom"       |
    | id   | the custom condition id                  | string         |
    | data | custom properties ^optional^             | dictionary     |

??? example

    ===! "YAML"

        ```yaml
        type: custom
        id: is_item_damaged
        data:
          target: /item_in/0
        ```

    === "JSON"

        ```json
        {
            "type": "custom",
            "id": "is_item_damaged",
            "data": {
                "target": "/item_in/0"
            }
        }
        ```