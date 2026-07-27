# Changelog

All notable changes to this project are documented here.

## [1.0.1] - 2026-07-26

### Fixed

- Recipe-book entries that bundle multiple alternative recipes under one group (e.g. fences, stairs, slabs, doors) could be misclassified entirely as Vanilla or entirely as Modded when a mod reused a vanilla recipe group for its own items, causing vanilla alternatives to vanish from the Vanilla tab (or vice versa). Mixed entries are now split so each tab only shows and cycles through the alternatives that belong there.

## [1.0.0] - 2026-07-20

Initial release.

### Added

- Three filter tabs on the crafting recipe book — **All**, **Vanilla**, and **Modded** — positioned along the top edge of the book panel.
- Namespace-based recipe classification: a recipe is Vanilla or Modded based on the registry namespace of the item it *produces*, not its recipe ID, ingredients, or which mod added it.
- Filtering works across the crafting table, furnace, smoker, and blast furnace recipe books, at all GUI scales.
- Selected tab persists for the current game session.
