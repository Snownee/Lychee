# Update Notes

## 26.0.11

- Fixed the client recipe cache overwriting the server cache in singleplayer.

## 26.0.10

- Reworked block clicking recipes:
    - Added `can_destroy` (default false). The block is no longer destroyed when a recipe matches unless this is true.
    - Added `action` (default `["start"]`). `start`, `stop` and `abort` are supported.
- Reworked `set_item` behavior. It is repeatable now, consumes the original input and puts the output back into the same slots.
- Added a client side strategy for post actions.
- Added custom recipe viewer slot layout for third-party recipe categories.
- Fixed several crafting recipe issues.

## 26.0.6

- Fixed several crafting recipe issues.
- Fabric API is now bundled with jarJar.

## 26.0.5

- No user-facing changes.

## 26.0.4

- Added the `lychee:sculk_spreading` recipe type.
- Added the `insert_item` and `extract_item` post actions.
- The `type` field of a post action can be omitted. The action is parsed as `if` in that case.
- `then` and `else` of the `if` action are optional now.
- Fixed custom conditions not working with KubeJS.

## 26.0.2

- Added a way to register third-party recipe categories.
- Fixed biome display name.

## 26.0.0

- Ported to 26.1.
- Recipe JSON updated for 26.1: ingredients use the holder-set syntax (item id, item id list or `#tag`), and item stacks use the `id` field.
