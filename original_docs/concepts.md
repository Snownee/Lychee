# Concepts

## Repeatability

Repeatability means this interaction can be bulk-processed. If any post action of a recipe is not repeatable, the recipe becomes unrepeatable and its `max_repeats` is forced to 1. The ["place block" action](post-action.md#place-block) is one example, because it is nonsense to place single block at a position for multiple times. Other examples include "set block", "damage item", "insert item", "extract item", "copy component", "remove component", "copy durability", and custom actions with `repeatable: false`.

For example, in the case of logs burning into charcoals, if you burn a stack of logs, it will repeat the post actions for 64 times and drop 64 charcoals. But if you add a "place block" action to the recipe, it becomes unrepeatable and will only drop one charcoal.
