# Extra Features

## YAML recipes

You can now write any type of recipe in YAML format. All you need to do is to put the the file with `.yaml` extension in the `data/<namespace>/recipe` folder.

This feature can be disabled in the config (`yamlRecipes.enable`).

## `lychee:lightning_immune`

This entity-type tag is used to make entity immune to lightning damage and to prevent them from starting fires when struck by lightning.

## `lychee:lightning_fire_immune`

This entity-type tag is used to prevent entity from starting fires when struck by lightning.

## `lychee:fire_immune`

This item tag is used to prevent item from being destroyed by fire or lava.

## `lychee:dispenser_placement`

This item tag is used to allow a `BlockItem` to be placed by dispensers. Fallable blocks can be placed by dispensers without this tag, controlled by the config `dispenserFallableBlockPlacement`. Droppers are not affected.