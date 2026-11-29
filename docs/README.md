# Preface

!!! info
    This is the documentation for Lychee 26.1. If you are using a different version, please select the correct version in the bottom right corner of the page.

Lychee is a mod that allows you to define custom interactions using YAML/JSON recipes and datapack.

You can download Lychee on CurseForge:

- [Lychee (NeoForge)](https://www.curseforge.com/minecraft/mc-mods/lychee)
- [Lychee (Fabric)](https://www.curseforge.com/minecraft/mc-mods/lychee-fabric)

Currently Lychee has support for the following recipe type (with JEI/REI support!):

- Use or click on a block with item
- Item entity burning
- Item entity inside a specific block (or liquid)
- Anvil crafting
- Falling block crushing items or block
- Lightning channeling
- Item exploding
- Block exploding
- Sculk spreading
- Random block ticking (No JEI/REI/EMI integration)
- Dripstone dripping (requires Dripstone Fluid Lib)
- Advanced shaped crafting
- Entity ticking (No JEI/REI/EMI integration)

## Dependencies Information

- Kiwi (required)
- Fabric API (bundled in the Fabric version)
- Cloth Config (optional)

## Adding Recipes

To create a new recipe that works in every world you create, you will need a datapack loader mod, such as [OpenLoader](https://www.curseforge.com/minecraft/mc-mods/open-loader).

Or you can add recipes using [KubeJS](https://www.curseforge.com/minecraft/mc-mods/kubejs) (NeoForge version only).

## Contact

Having trouble creating recipe, or got an idea for Lychee? You can [join our Discord](http://discord.snownee.com/), or [create a new issue in Lychee's GitHub repository](https://github.com/Snownee/Lychee/issues).

## Frequently Asked Questions

### Why is my recipe not working?

1. Make sure your recipe file is a valid JSON/YAML. You can click the corresponding link to validate your [JSON](https://jsonformatter.org/)/[YAML](https://jsonformatter.org/yaml-validator).
2. Check if your recipe is shown in JEI/REI/EMI. If not, search the error output in logs for some helpful information.

### CraftTweaker integration?

Besides the [KubeJS integration](kubejs.md) (NeoForge version only), Lychee does not bundle integrations for other recipe mods. You can add recipes in JSON format. For CraftTweaker, here is an example usage in their documentation: [CraftTweaker](https://docs.blamejared.com/1.21.1/en/vanilla/api/recipe/manager/GenericRecipesManager/#addjsonrecipe).

There is a utility library from the community you may want to know:

 - [LycheeTweaker for CraftTweaker](https://github.com/lyuxc-unknow/LycheeTweaker) by lyuxc-unknow
