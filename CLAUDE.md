# CLAUDE.md — Recipe Book Tabs

Client-side Fabric mod for Minecraft 1.21.1. Adds three filter tabs (All / Vanilla / Modded) to the vanilla crafting recipe book, filtering by output item namespace.

Full project plan: `Recipe_Book_Tabs_Project_Plan_v3.md` in repo root (gitignored). Read it only if deeper rationale is needed.

## Current state

* Milestone 1 (Setup): COMPLETE.
* Milestone 2 (Core Filtering): COMPLETE. Namespace filtering works via `RecipeBookWidgetMixin`, verified live in-game. Key outcomes below — full task log moved to the project plan.
* Milestone 3 (UI / Tabs): COMPLETE. Three custom top-edge tabs (All / Vanilla / Modded) replace the debug keybind; user-verified live in a modded world — switching tabs filters the shown recipes correctly. Key outcomes below — full task log moved to the project plan.
* Milestone 4 (Integration): COMPLETE. Tested against a vanilla baseline plus Tech Reborn and Macaw's Bridges — all 8 tasks PASS, no crashes/regressions found. Decision: **stay pinned to 1.21.1**, no version-bound widening. Key outcomes below — full task log moved to the project plan.
* **Currently working on: Milestone 5 (Polish & Release) — tasks 1–8 below, none started yet.**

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

## Established technical facts (from Milestone 4 — rely on these, don't rediscover)

* **Test mod sets used:** Tech Reborn `5.11.19` (+ its bundled `reborncore`/`team_reborn_energy`) and Macaw's Bridges, alongside a vanilla-only baseline. Both installed in the dev `run/mods` folder and confirmed loading cleanly (no dependency-resolution errors, no Mixin apply errors).
* **Farmer's Delight Refabricated tried first, rejected — not a `recipebooktabs` bug:** installing `FarmersDelight-1.21.1-3.3.3+refabricated.jar` alongside Tech Reborn made `runClient` fail at Fabric Loader's dev-environment mod-remapping step, before any mod (including ours) finishes loading — `net.fabricmc.loader.impl.discovery.RuntimeModRemapper.remap` → `NullPointerException` in `EnumExtensionClassVisitor.visitEnd`. Root-caused by extracting `farmersdelight.classtweaker` from the jar: it uses the newer Fabric `transitive-extend-enum` class-tweaker feature to add entries to vanilla's `RecipeBookGroup` (`class_314`) and `CookingRecipeCategory` (`class_5421`) enums, which trips a bug in Fabric Loader `0.19.3`'s handling of that feature during remapping. Tech Reborn's jar has no `.classtweaker` file and isn't implicated. Confirmed `0.19.3` is already the latest released Fabric Loader (no newer patch available to try), so this mod was swapped out for Macaw's Bridges rather than touching the version pin. Worth remembering if any *other* future test mod also extends vanilla enums via a class tweaker — same crash should be expected.
* **Vanilla-only baseline — PASS.** Verified across all book variants (crafting table, furnace, smoker, blast furnace) and all 4 GUI scales: `All` matched the full vanilla list, `Vanilla` matched `All` exactly, `Modded` was empty.
* **Recipe-count check — PASS.** `All` == `Vanilla` + `Modded` held for both Tech Reborn and Macaw's Bridges; no recipes silently dropped or double-counted (exact counts weren't recorded, just confirmed accurate).
* **Classification spot-check — PASS.** Confirmed live: (a) a mod recipe whose output is a vanilla item showed up correctly under the Vanilla tab; (b) a datapack/mod-overridden vanilla recipe also showed up correctly under Vanilla. No `RecipeResultCollection` multi-recipe/mixed-namespace edge case was encountered in either mod set — nothing to report there, not necessarily proof it can't happen with other mods.
* **Crash-safety — PASS, confirmed both statically and live.** Read vanilla's `ClientRecipeBook.reload()`/`toGroupedMap()` source: every `RecipeResultCollection` passed to its constructor comes from a `List<RecipeEntry<?>>` that receives its first entry in the same step the list is created — there is no code path that constructs one with zero recipes. `RecipeResultCollection.getAllRecipes()` therefore can't return an empty list, so `recipebooktabs$isVanilla`'s `.get(0)` can't throw `IndexOutOfBoundsException`, for vanilla or modded recipes alike (mods register through this same `reload()` path). Live testing with real mod data across all book variants/GUI scales produced zero crashes, consistent with the static proof.
* **Regression pass — PASS.** Search box, left-side vanilla group tabs, toggle-craftable-only button, and shift-click crafting (ghost slots) all still work correctly alongside the new top tab row — closes the gap flagged as unverified in the M3 facts.
* **Performance — PASS.** Rapidly opening/closing the recipe book and switching tabs with Tech Reborn installed (the larger of the two test mod sets) showed no stutter or FPS drop from the per-switch `removeIf` + registry-lookup filtering pass.
* **Version-bound decision: stay pinned to `1.21.1`, no widening.** Per the existing Rule, this discussion was gated on M4 testing — testing found no reason to widen the bound.

## Milestone 5 — Polish & Release (NOT STARTED)

Goal: ship a polished v1.0.0 release with real documentation and public distribution. Deliverable: a rewritten README (must document the namespace classification rule), a changelog, a verified production build (not just the Loom dev environment), and published listings on Modrinth and CurseForge tagged v1.0.0.

**Scope note:** the original roadmap line mentioned an "optional config for default tab" — dropped. It directly conflicts with the established Rule ("No config file persistence in V1"; "config GUI" listed as out of scope for V1), and that Rule is authoritative ("do not revisit"). Default tab stays session-only static state (`FilterMode`), as already decided.

Tasks:

1. Rewrite `README.md` — it's still the unedited Fabric template boilerplate (currently says "This template is available under the CC0 license", which is wrong for this project — MIT, see `LICENSE`). Needs: what the mod does, the three tabs, the namespace classification rule (output item namespace decides Vanilla vs. Modded — recipe ID/ingredients are irrelevant, per the Rules section), supported Minecraft/Fabric versions, install instructions, license.
2. Write `CHANGELOG.md` (doesn't exist yet) — at minimum a `v1.0.0` entry summarizing the full feature set (three filter tabs, namespace-based classification), since there's no prior release to diff against.
3. Production build smoke test: `./gradlew build`, then run the built jar in a real (non-dev, non-Loom) Fabric 1.21.1 client. Everything tested so far (M2–M4) has been through `runClient` in the Loom dev environment — a genuine production install has never been verified, and dev-environment behavior (e.g. mixin remapping) isn't always identical to production.
4. Review `fabric.mod.json` for release-readiness: confirm description, homepage/sources links, license, and dependency bounds are accurate; nothing dev-only leaking through.
5. Tag the release in git (`v1.0.0`) and push the tag.
6. Publish to Modrinth as v1.0.0. Requires your own Modrinth account — I can't do this myself.
7. Publish to CurseForge as v1.0.0. Requires your own CurseForge account — same limitation.
8. Record the v1.0.0 release in this file once published, closing out the roadmap — this is the last planned milestone.
