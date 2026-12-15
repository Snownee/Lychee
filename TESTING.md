# Testing

Lychee is tested on two automated layers, plus a manual client smoke test.

| Command | What it runs |
|---|---|
| `./gradlew test` | JUnit 5 tests in `src/test/java` (pure logic, e.g. JSON fragments; no game bootstrap). |
| `./gradlew runGameTest` | Vanilla GameTest on a real dedicated server, with the real mod, datapack and recipe cache. Writes `build/test-results/gametest/TEST-gametest.xml`. |
| `./gradlew check` / `./gradlew build` | Both of the above (Loom wires `runGameTest` into `check`). Use `-x runGameTest` to skip the in-game tests. |
| `./gradlew runClient` | Manual smoke test; see the client checklist below. |

## In-game GameTests (`src/gametest`)

We use the **vanilla GameTest framework** through Fabric API's `fabric-gametest-api-v1`, set up by Loom's
`fabricApi.configureTests { ... }`. No custom test runner is maintained.

- Loom creates the `gametest` source set and the `runGameTest` task. The test mod is a separate, dev-only mod
  (`lychee_gametest`), so nothing under `src/gametest` ends up in the published jar.
- `runGameTest` starts a headless dedicated server in `build/run/gameTest` and exits by itself. A failing assertion
  fails the Gradle task; `runGameTest` also fails when the XML report is missing or contains no test cases, so a
  silently unloaded test mod cannot pass.
- Client GameTests are intentionally disabled (`enableClientGameTests = false`): they need a graphical client and
  EULA acceptance, and Lychee's client surface is mostly rendering and recipe viewer UI.

Behavioural coverage today: `item_burning`, `item_inside`, `random_block_ticking`, `block_crushing` (including a
negative landing-block case), `block_interacting`, `block_clicking` (abort and stop), `entity_ticking`,
`item_exploding`, `block_exploding`, `lightning_channeling`, `anvil_crafting` and `sculk_spreading`. Every recipe
type has a fixture recipe loaded by `RecipeLoadingTests`.

`PostActionTests` covers the action pipeline through real player interactions: `if`/`else`, `exit`, `delay`,
`random`, `execute`, `move`, `move_towards_face`, `drop_item`, `drop_xp`, `cycle_state_property`, `explode`,
`insert_item`, `extract_item`, `set_item`, `damage_item`, `add_item_cooldown` and `prevent_default`.

Actions not covered yet: `set_block`, `anvil_damage_chance`, the item-component actions (`copy_durability`,
`copy_component`, `remove_component`) and `custom` actions registered by other mods.

### Layout

```
src/gametest/java/snownee/lychee/gametest/
  GameTestSupport.java         shared helpers (fixture id rule, loading assertion)
  RecipeLoadingTests.java      one fixture recipe per LycheeRecipeType
  ItemBurningTests.java
  ItemInsideTests.java
  RandomBlockTickingTests.java
  BlockCrushingTests.java      matching landing block + a negative case
  InteractionTests.java        block_interacting + block_clicking abort/stop
  EntityTickingTests.java
  ExplosionTests.java          item_exploding + block_exploding
  LightningChannelingTests.java
  AnvilCraftingTests.java
  SculkSpreadingTests.java
  PostActionTests.java        action pipeline (conditions, flow, item/world actions)
src/gametest/resources/fabric.mod.json
src/gametest/resources/data/lychee_gametest/recipe/<type path>.json
```

### Adding a test

1. Add the fixture recipe under `src/gametest/resources/data/lychee_gametest/recipe/`. The file name must be the
   path of the `LycheeRecipeType` id (`item_burning` -> `lychee_gametest:item_burning`); `RecipeLoadingTests`
   enforces this for every type. Prefer JSON over YAML so the test does not depend on `enableYamlRecipes`.
2. Add a test class in `snownee.lychee.gametest` and list it under the `fabric-gametest` entrypoint in
   `src/gametest/resources/fabric.mod.json`.
3. Test methods must be `public`, non-static, return `void` and take a single `GameTestHelper`:
   `@GameTest(maxTicks = 100) public void myTest(GameTestHelper helper)`.
4. Build the scene with `helper.setBlock(...)` / `helper.spawnItem(...)` using **relative** coordinates (see the
   default `fabric-gametest-api-v1:empty` structure). When calling world APIs directly, convert with
   `helper.absolutePos(...)` / `helper.absoluteVec(...)`.
5. Finish with `helper.succeedWhen(...)` (polls an assertion every tick until the deadline, then fails) or
   `helper.startSequence().thenIdle(n).thenExecute(assertion).thenSucceed()`. Do not put assertions inside
   `runAfterDelay`; sequence stages report assertion failures as test failures, bare delayed callables do not.
6. Set `maxTicks` long enough for the slowest step (falling blocks need ~20+ ticks; the default is 20).

Behaviour tests should use blocks and items that the bundled example recipes in `data/lychee/recipe/` do not use:
those examples are also loaded by the dev datapack, and an unrelated recipe could otherwise match first.

### Filtering and troubleshooting

- Run a subset: `./gradlew runGameTest -PgametestFilter=<selector>`. The value is passed to vanilla's test
  selection (`-Dfabric-api.gametest.filter`), e.g. `lychee_gametest:*`. A selector that matches nothing makes the
  server exit non-zero.
- Fresh world: delete `build/run/gameTest` and run again.
- Server log: `build/run/gameTest/logs/latest.log` (recipe decoding errors are logged here).
- Report: `build/test-results/gametest/TEST-gametest.xml`.
- If a fixture is missing or fails to decode, `RecipeLoadingTests` reports the expected recipe id.
- A `runGameTest` failure right after `Test selection matcher (...) found no tests` (process exit value `-1`)
  means `-PgametestFilter` matched nothing.

### Watching GameTests in a client

`./gradlew runClientGametest` launches a dev client with the `lychee_gametest` test mod loaded. In a
singleplayer world with cheats enabled, `/test run <test id>` runs one test; `/lychee_gametest runall
[pauseTicks]` runs every `lychee_gametest` test one at a time at the same position, keeps each finished
test scene visible for `pauseTicks` (default 20, max 1200; 20 ticks = 1 second) before clearing it and
starting the next test. Progress is shown on a boss bar; the game test framework's per-test chat is
muted while the sequence runs, so chat only receives the final summary. `/lychee_gametest stop` aborts
the sequence. The command places the test structure above the surface, three blocks towards +Z from
the command source (usually the player) when it is invoked. This run directory is
`build/run/client-gametest-watch`, separate from Loom's `build/run/clientGameTest` (which the client
GameTest task clears before each run).

### Manual client checklist (not covered by GameTest)

GameTest runs the server side only. Client-only behaviour still needs a manual `runClient` pass:

- JEI/REI recipe categories, widgets, ingredient rendering and the prevention tips.
- Client-side interaction prediction for `block_interacting` / `block_clicking` (`requiresClient` recipe types),
  including the "prevent default" feedback.
- Dripstone particles and other client effects.
- YAML recipe loading with `enableYamlRecipes` enabled (the fixtures use JSON).

Dripstone dripping is only covered by its fixture loading: the random tick hook is inert without Dripstone Fluid Lib
(`CommonProxy.hasDFLib`), which is not part of the dev runtime.
