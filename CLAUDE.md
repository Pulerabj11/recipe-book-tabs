# CLAUDE.md — Recipe Book Tabs

Client-side Fabric mod for Minecraft 1.21.1. Adds three filter tabs (All / Vanilla / Modded) to the vanilla crafting recipe book, filtering by output item namespace.

Full project plan: `Recipe_Book_Tabs_Project_Plan_v3.md` in repo root (gitignored). Read it only if deeper rationale is needed.

## Current state

* Milestone 1 (Setup): COMPLETE.
* Milestone 2 (Core Filtering): COMPLETE. Namespace filtering works via `RecipeBookWidgetMixin`, verified live in-game. Key outcomes below — full task log moved to the project plan.
* Milestone 3 (UI / Tabs): COMPLETE. Three custom top-edge tabs (All / Vanilla / Modded) replace the debug keybind; user-verified live in a modded world — switching tabs filters the shown recipes correctly. Key outcomes below — full task log moved to the project plan.
* **Currently working on: Milestone 4 (Integration) — tasks 1–8 below, none started yet.**

<!-- Update the line above as tasks/milestones complete. -->

## Project facts

* Mod name: Recipe Book Tabs | Mod ID: `recipebooktabs`
* Package / maven_group: `io.github.pulerabj11.recipebooktabs`
* Repo: https://github.com/pulerabj11/recipe-book-tabs
* Entrypoints: `main` = `RecipeBookTabs` (MOD_ID, LOGGER, `id()` helper only — keep minimal); `client` = `client.RecipeBookTabsClient` (all real logic)
* Environment: `"client"` in fabric.mod.json. Client-side only. No server-side code, ever.
* Versions: MC pinned exactly `"1.21.1"` | Java 21 (Temurin) | Fabric Loader 0.19.3 | Fabric API 0.116.14+1.21.1 | Yarn 1.21.1+build.3 | Loom 1.17-SNAPSHOT
* Groovy build script. Split client/common sources ON. No Kotlin, no datagen.

## Rules (decided — do not revisit)

* License is MIT. LICENSE exists in repo root (copyright line filled in — done).
* Classify by output item namespace: output item in minecraft: registry = Vanilla, else Modded. Recipe ID and ingredients are irrelevant.
* Never widen the MC version bound past 1.21.1. Recipe book internals changed in 1.21.2+.
* Do not change version pins or bump dependencies unless explicitly asked. Fabric API minimum in fabric.mod.json is pinned to `>=0.116.14+1.21.1`.
* Selected tab persists for the session only (static client-side state). No config file persistence in V1.
* Out of scope for V1: per-mod filtering, whitelist/blacklist, server logic, config GUI, datapack-driven customization.

## Code conventions

* All logic lives in the `client` package. Mixins registered in `recipebooktabs.client.mixins.json`.
* Read the decompiled vanilla sources (genSources output, Loom-attached) before writing any mixin or widget code. Use exact Yarn names — do not guess method/field names.
* Match vanilla UI patterns: study `RecipeGroupButtonWidget` / the `tabButtons` loop in `RecipeBookWidget.reset()` before building the filter tabs.

## Build / run / verify

* `./gradlew build` — compile. `./gradlew runClient` — launch dev client. Gradle wrapper only; no system Gradle.
* After any change: confirm compile passes and `runClient` launches without crashing.
* For any change touching the tab UI or filtering: open the crafting recipe book, click all 3 tabs, verify filtering and visuals at GUI scales 1–4. Vanilla-only world first (Modded tab shows nothing), then add content mods to the run mods folder.

## Established technical facts (from Milestone 2 — rely on these, don't rediscover)

* **Filter injection:** `RecipeBookWidgetMixin` uses `@ModifyVariable` on `refreshResults(boolean)` at INVOKE of `RecipeBookResults.setResults(List, Z)`, `ordinal = 1` (`list2`; `list` is ordinal 0). Target descriptor and ordinal verified live — do not change.
* **Classification chain:** `collection.getAllRecipes().get(0)` (representative recipe — same convention as vanilla's `RecipeResultCollection.shouldHaveSingleOutput`) → `.value().getResult(registryManager)` (`Recipe#getResult` takes `RegistryWrapper.WrapperLookup`; `DynamicRegistryManager` satisfies it) → `ItemStack.getItem()` → `Registries.ITEM.getId(item).getNamespace()`. Vanilla = `"minecraft"`.equals(namespace). `registryManager` via `RecipeResultCollection.getRegistryManager()`.
* **State:** `client/FilterMode.java` enum (`ALL`, `VANILLA`, `MODDED`) holds the current mode as static state on the enum itself (`getCurrent()` / `setCurrent()` / `cycleCurrent()`).
* **Re-triggering the filter:** `RecipeBookWidget.refresh()` is public and calls `refreshResults(false)` when the book is open. Screens implement `RecipeBookProvider` (`getRecipeBookWidget()`). No invoker mixin needed — call `refresh()` after changing `FilterMode`.
* **Keybinding gate gotcha (general fact, keep in mind for any future screen-scoped input handling):** regular `KeyBinding`s never register presses while any screen is open (`Keyboard.onKey` only forwards when `client.currentScreen == null`). Screen input flows through `Screen.keyPressed` → `RecipeBookWidget.keyPressed` instead. M2's debug keybind (`G`, cycled `FilterMode` via a `keyPressed` inject) relied on this and has since been removed in M3 task 6 — mentioned here only because the underlying gate behavior is still true of the target class and would bite again if any future feature needs a screen-scoped hotkey.

## Established technical facts (from Milestone 3 — rely on these, don't rediscover)

* **`FilterTabButton` widget:** `client/FilterTabButton extends ToggleButtonWidget` (same base vanilla's `RecipeGroupButtonWidget` uses), one instance per `FilterMode`, fully overriding `renderWidget` (background sprite → `drawItemWithoutEntity` icon → `drawScrollableText` label, the inherited `ClickableWidget` helper that auto-scrolls long labels). Ctor takes just the `FilterMode`; icon (`Items.CRAFTING_TABLE`/`GRASS_BLOCK`/`STONE_BRICKS`) and translatable label (`recipebooktabs.tab.{all,vanilla,modded}`, lang file `assets/recipebooktabs/lang/en_us.json`) are resolved internally. Fixed size `WIDTH = 49`, `HEIGHT = 18`. Has a `Tooltip` of its own label.
* **Custom textures:** `assets/recipebooktabs/textures/gui/sprites/recipe_book_tabs/{tab,tab_selected}.png`, loaded via the same `ButtonTextures` + `textures.get(true, this.toggled)` pattern vanilla uses (no `.mcmeta` — plain blit, not nine-slice). Generated procedurally (no image editor available in this environment) matching vanilla's bevel palette (`#000000` border, `#FFFFFF` highlight, `#555555` shadow, fill `#8B8B8B`/`#C6C6C6` unselected/selected), with corner-rounding moved from vanilla's two **left** corners to the two **top** corners and the flush/hidden edge moved from **right** to **bottom** — mirrors vanilla's left-side tab shape rotated 90° for a top-mounted row. Placeholder art; redo by hand later if the procedural look doesn't hold up, but not blocking.
* **Positioning formula:** `i = (parentWidth - 147) / 2 - leftOffset`, `j = (parentHeight - 166) / 2` (identical to `RecipeBookWidget`'s own book-panel origin — confirmed scale-independent and identical across crafting/furnace/smoker/blast-furnace book variants). 3 tabs tile `x = i, i+49, i+98` (`147 / 3 = 49`, spans the book's exact width) at `y = j - FilterTabButton.HEIGHT` (flush with the book's top edge, zero overlap).
* **Wiring lives in `RecipeBookWidgetMixin`:** `@Inject(method = "reset", at = TAIL)` clears and rebuilds all 3 `FilterTabButton`s every call (mirrors vanilla's own `tabButtons` rebuild) and repositions them with the formula above — rebuilding (not just repositioning) is what keeps `toggled` correct across close/reopen, since the ctor re-reads `FilterMode.getCurrent()`. `@Inject(method = "render", at = TAIL)` does its own `push()`/`translate(0,0,100)`/`pop()` around the 3 buttons (deliberately not targeting an `@At("INVOKE")` point inside vanilla's own render body, to avoid depending on a fragile bytecode offset) — lands at the same z=100 depth as vanilla's own content. `@Inject(method = "mouseClicked", at = HEAD, cancellable = true)` hit-tests the 3 buttons before any vanilla click logic runs (safe: our tab row's `y` range can never overlap the search field/toggle-craftable button/left group tabs, so priority order can't matter); on a hit it sets `FilterMode`, toggles the 3 buttons' visual state, and calls the existing `@Shadow refresh()`. New `@Shadow`s needed to compile-reference target members: `isOpen()`, `leftOffset`, `parentWidth`, `parentHeight`.
* **Debug keybind fully removed:** `RecipeBookWidgetMixin`'s `keyPressed` inject and `RecipeBookTabsClient.CYCLE_FILTER_MODE_KEY` are both gone; `RecipeBookTabsClient` is now just the `onInitializeClient()` log line. `@Shadow refresh()` was kept (still used by the click handler above).
* **Verified live in-game (user-confirmed):** launched with content mods loaded, switched between All/Vanilla/Modded tabs, recipes filtered correctly per tab. Not separately re-confirmed: a vanilla-only world (Modded tab should show nothing), all 4 GUI scales, or that the search box / left-side vanilla group tabs still behave correctly alongside the new row — worth a look if anything odd turns up, but not blocking M4.

## Milestone 4 — Integration (NOT STARTED)

Goal: confirm the mod behaves correctly and performs acceptably across vanilla and multiple real-world modpacks, closing out classification/filtering work with coverage beyond the 1–2 test mods used ad hoc in M2/M3. Deliverable: documented pass/fail results across ≥2 distinct mod sets + a vanilla baseline, no crashes/regressions, and an explicit recorded decision on whether the 1.21.1 version-pin discussion (gated by the existing Rule) is now warranted.

Tasks:

1. Assemble test environments: a vanilla-only baseline (reuse the M2/M3 setup) plus at least 2 distinct content-mod sets in the dev `run/mods` folder, chosen to differ from each other in recipe style (e.g. a large tech/industrial mod vs. a smaller exploration/magic mod) so classification isn't only exercised against one mod's conventions.
2. Vanilla-only baseline pass: with no mods installed, confirm `All` matches the full vanilla recipe list, `Vanilla` matches `All` exactly, and `Modded` is empty — across the crafting table and furnace/smoker/blast-furnace book variants, at GUI scales 1–4.
3. Per-modpack recipe-count check: for each mod set, confirm `All`'s count == `Vanilla`'s count + `Modded`'s count (the filter isn't silently dropping or double-counting recipes).
4. Per-modpack classification spot-check against the documented rule (output item namespace, not recipe ID): (a) a mod recipe whose *output* is a vanilla item classifies as Vanilla, (b) a datapack/mod-overridden vanilla recipe classifies correctly, (c) if any mod surfaces a `RecipeResultCollection` with multiple recipes behind one result that disagree in namespace, confirm the "first recipe wins" convention (M2 finding) still lands on a sane classification.
5. Crash-safety check: confirm `recipebooktabs$isVanilla`'s `getAllRecipes().get(0)` never hits an empty list across every mod set tested (would throw `IndexOutOfBoundsException`) — if it does, fixing it is in scope for this milestone, not just a testing footnote.
6. Regression pass: with each mod set, confirm the search box, left-side vanilla group tabs, toggle-craftable-only button, and shift-click crafting (ghost slots) all still work correctly alongside the new top tab row — flagged as unverified in the M3 facts, closes that gap.
7. Performance sanity check: using the mod set with the most recipes, repeatedly open/close the recipe book and switch tabs rapidly; watch for stutter or FPS drop from the per-switch `removeIf` + registry-lookup filtering pass.
8. Record results and the version-bound decision: log which mod sets were tested (names/versions) and pass/fail outcomes for tasks 2–7 directly in this file; per the existing Rule, explicitly state whether the 1.21.1 version-bound discussion is now warranted or the pin stays as-is.

## Roadmap (after Milestone 4)

* **M5 — Polish & Release (~3–5h):** optional config for default tab, README (must document the namespace classification rule) + changelog, publish to Modrinth and CurseForge as v1.0.0.
