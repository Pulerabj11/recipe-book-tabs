# Recipe Book Tabs

A client-side [Fabric](https://fabricmc.net/) mod for Minecraft that adds three filter tabs to the vanilla crafting recipe book, so you can quickly switch between vanilla recipes, modded recipes, or both.

## Features

Three tabs appear along the top edge of the crafting recipe book:

- **All** — every recipe, same as vanilla's default behavior.
- **Vanilla** — only recipes that produce a vanilla item.
- **Modded** — only recipes that produce a modded item.

The selected tab persists for the current game session.

## How classification works

A recipe is classified by the **namespace of the item it produces** — not by its recipe ID, its ingredients, or which mod added it.

- If the output item belongs to the `minecraft:` registry namespace, the recipe counts as **Vanilla**.
- Otherwise, it counts as **Modded**.

This means a mod-added recipe that crafts a vanilla item (e.g. a modded recipe for vanilla planks) shows up under **Vanilla**, and a datapack that overrides a vanilla recipe but still outputs a vanilla item also stays under **Vanilla**. Only recipes whose *output item* comes from another mod appear under **Modded**.

Some recipe-book entries bundle several alternative recipes together (for example, right-click cycling through different wood types for a fence). If an entry like that mixes vanilla and modded alternatives, it's split so each tab only shows and cycles through the alternatives that belong there.

## Requirements

- Minecraft `1.21.1` (exact version — recipe book internals changed in `1.21.2+`, so this mod isn't compatible with newer versions)
- [Fabric Loader](https://fabricmc.net/use/) `>=0.19.3`
- Java 21

No other mods are required — this mod doesn't depend on Fabric API.

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/) for Minecraft 1.21.1.
2. Download Recipe Book Tabs and place the `.jar` file in your `mods` folder.
3. Launch the game and open the crafting recipe book (or a furnace/smoker/blast furnace) to see the new tabs.

## License

[MIT](LICENSE)
