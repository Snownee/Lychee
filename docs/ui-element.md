# UI Elements

_Since 6.3_

## Basic Format

| Name       | Description                                          | Type / Literal                                                                                                                                                   |
| ---------- | ---------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| type       | type                                                 | string                                                                                                                                                           |
| pos        | element position ^optional^{ title="default: [0, 0]" } | number\[2]                                                                                                                                                     |
| sort_order | render order, greater value renders on top ^optional^{ title="default: 0" } | int                                                                                                                                                              |
| size       | element size ^optional^{ title="default: [16, 16]" } | int\[2]                                                                                                                                                          |
| tooltip  | tooltip ^optional^                                   | [TextComponent](https://minecraft.wiki/w/Text_component_format?oldid=2725300) \| [TextComponent](https://minecraft.wiki/w/Text_component_format?oldid=2725300)[] |
| on_input | input action name to be posted ^optional^            | string                                                                                                                                                           |
| opacity  | opacity ^optional^{ title="default: 1" }             | number (0–1)                                                                                                                                                     |
|          | additional properties...                             |                                                                                                                                                                  |

Note: the `opacity` field is currently not applied by the renderer.

## Sprite Element

!!! note "Format"

    | Name  | Description                                | Type / Literal      |
    | ----- | ------------------------------------------ | ------------------- |
    | type  | type                                       | "sprite"            |
    | id    | sprite id                                  | string (Identifier) |
    | scale | scale ^optional^{ title="default: 1" }     | number              |

## Text Element

!!! note "Format"

    | Name       | Description                                             | Type / Literal                                                                |
    | ---------- | ------------------------------------------------------- | ----------------------------------------------------------------------------- |
    | type       | type                                                    | "text"                                                                        |
    | text       | text                                                    | [TextComponent](https://minecraft.wiki/w/Text_component_format?oldid=2725300) |
    | dark_text  | dark theme text ^optional^                              | [TextComponent](https://minecraft.wiki/w/Text_component_format?oldid=2725300) |
    | color      | default color ^optional^{ title="default: #666666" }    | string (TextColor)                                                            |
    | dark_color | dark theme color ^optional^{ title="default: #BBBBBB" } | string (TextColor)                                                            |
    | shadow     | draw shadow ^optional^{ title="default: false" }        | true \| false                                                                 |
    | centered   | center text ^optional^{ title="default: false" }        | true \| false                                                                 |

## Game Element Properties

Game element is a special element type that needs to be rendered in 3D space. Currently, it contains two types: `block` and `item`.

!!! note "Format"

    | Name            | Description                                           | Type / Literal |
    | --------------- | ----------------------------------------------------- | -------------- |
    |                 | properties in [Basic Format](#basic-format)           |                |
    | local_pos       | local position ^optional^{ title="default: [0, 0, 0]" } | number\[2] \| number\[3] |
    | rotation        | rotation ^optional^{ title="default: [0, 0, 0]" }       | number\[2] \| number\[3] |
    | rotation_offset | rotation offset ^optional^{ title="default: [0, 0, 0]" } | number\[2] \| number\[3] |
    | scale           | scale ^optional^{ title="default: 1" }                   | number (> 0)             |
    |                 | additional properties...                              |                |

## Item Element

!!! note "Format"

    | Name       | Description                                  | Type / Literal      |
    | ---------- | -------------------------------------------- | ------------------- |
    | type       | type                                         | "item"              |
    | id         | the item resource id                         | string (Identifier) |
    | count      | item amount ^optional^{ title="default: 1" } | int                 |
    | components | item components ^optional^                   | dictionary          |

    The `id` field also accepts the item argument syntax, such as `"3x sand"` or `"minecraft:furnace[lit=true]"`. In that case the `components` field must not be specified.

## Block Element

!!! note "Format"

    | Name  | Description              | Type / Literal                                    |
    | ----- | ------------------------ | ------------------------------------------------- |
    | type  | type                     | "block"                                           |
    | block | the block being rendered | [BlockPredicate](general-types.md#blockpredicate) |