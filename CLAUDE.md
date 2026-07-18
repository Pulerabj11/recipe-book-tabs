# CLAUDE.md — Recipe Book Tabs

Client-side Fabric mod for Minecraft 1.21.1. Adds three filter tabs (All / Vanilla / Modded) to the vanilla crafting recipe book, filtering by output item namespace.

Full project plan: `Recipe\_Book\_Tabs\_Project\_Plan\_v2.md` in repo root (gitignored). Read it only if deeper rationale is needed.

## Current state

* Milestone 1 (Setup): COMPLETE. Dev environment runs, both entrypoints verified, genSources done, repo pushed.
* Milestone 2 (Core Filtering): COMPLETE. Namespace filtering works via `RecipeBookWidgetMixin`, switchable with the temporary debug keybind (G), verified live in-game against a vanilla-only test world. No UI yet — that's Milestone 3.
* **Currently working on: nothing started yet — Milestone 3 (UI / Tabs) is next.**

<!-- Update the line above as milestones complete. -->

## Project facts

* Mod name: Recipe Book Tabs | Mod ID: `recipebooktabs`
* Package / maven\_group: `io.github.pulerabj11.recipebooktabs`
* Repo: https://github.com/pulerabj11/recipe-book-tabs
* Entrypoints: `main` = `RecipeBookTabs` (MOD\_ID, LOGGER, `id()` helper only — keep minimal); `client` = `client.RecipeBookTabsClient` (all real logic)
* Environment: `"client"` in fabric.mod.json. Client-side only. No server-side code, ever.
* Versions: MC pinned exactly `"1.21.1"` | Java 21 (Temurin) | Fabric Loader 0.19.3 | Fabric API 0.116.14+1.21.1 | Yarn 1.21.1+build.3 | Loom 1.17-SNAPSHOT
* Groovy build script. Split client/common sources ON. No Kotlin, no datagen.

## Rules (decided — do not revisit)

* License is MIT. A LICENSE file must exist in repo root.
* Classify by output item namespace: output item in minecraft: registry = Vanilla, else Modded. Recipe ID and ingredients are irrelevant.
* Never widen the MC version bound past 1.21.1. Recipe book internals changed in 1.21.2+.
* Do not change version pins or bump dependencies unless explicitly asked. Fabric API minimum in fabric.mod.json is pinned to `>=0.116.14+1.21.1` (done in Milestone 2 task 7, once real API usage existed).
* Selected tab persists for the session only (static client-side state). No config file persistence in V1.
* Out of scope for V1: per-mod filtering, whitelist/blacklist, server logic, config GUI, datapack-driven customization.

## Code conventions

* All logic lives in the `client` package. Mixins registered in the client mixin config.
* Read the decompiled vanilla sources (genSources output, browsable in the Loom-attached MC sources) before writing any mixin. Use exact Yarn names — do not guess method/field names.
* Match vanilla UI patterns when doing UI work (Milestone 3): study `RecipeGroupButtonWidget` / the `tabButtons` loop in `RecipeBookWidget.reset()`.

## Build / run / verify

* `./gradlew build` — compile. `./gradlew runClient` — launch dev client. Gradle wrapper only; no system Gradle.
* After any change: confirm compile passes and `runClient` launches without crashing.
* Milestone 2 testing: use the debug keybind to cycle filter modes. Test vanilla-only first (Modded should show nothing), then add 1–2 content mods to the run mods folder and verify counts.

## Milestone 2 — Core Filtering (COMPLETE)

Goal: filtering works via code, no UI. Switchable via debug keybind.

Injection point (already scouted): `RecipeBookWidget.refreshResults(boolean)` prunes a `List<RecipeResultCollection>` via successive `removeIf` calls before `recipesArea.setResults(...)`. Add the namespace filter as one more removal step — either `@Inject` before `setResults` and mutate the list, or `@ModifyVariable` on the list. Vanilla re-invokes `refreshResults` on tab/search changes, so re-triggering it on filter change is sufficient.

Tasks:

1. DONE. Read `RecipeBookWidget.refreshResults`, `RecipeResultCollection`, `ClientRecipeBook` in decompiled sources. Confirmed scouted structure exactly: `refreshResults(boolean resetCurrentPage)` is private, builds `list2` via `Lists.newArrayList(list)` then chained `removeIf` calls, ends with `this.recipesArea.setResults(list2, resetCurrentPage)` at the tail — filter goes here as one more `removeIf` (or `@ModifyVariable` on `list2`). Result item access: `RecipeResultCollection.getAllRecipes()` → `RecipeEntry<?>` → `.value().getResult(registryManager)` → `ItemStack`; registryManager via `RecipeResultCollection.getRegistryManager()`. `ClientRecipeBook.getResultsForGroup(RecipeBookGroup)` confirmed. Note: since `refreshResults` is private, task 5's re-trigger may be able to reuse the existing public `RecipeBookWidget.refresh()` instead of a dedicated invoker mixin.
2. DONE. Classification accessor chain confirmed in decompiled sources: `recipeResultCollection.getAllRecipes().get(0)` (representative recipe, same convention vanilla uses in `RecipeResultCollection.shouldHaveSingleOutput`) → `.value().getResult(registryManager)` (note: `Recipe#getResult` takes `RegistryWrapper.WrapperLookup`, satisfied by `DynamicRegistryManager`) → `ItemStack.getItem()` → `Registries.ITEM.getId(item)` → `Identifier.getNamespace()`. Vanilla = `"minecraft"`.equals(namespace).
3. DONE. Added `FilterMode` enum (`ALL`, `VANILLA`, `MODDED`) at `client/FilterMode.java`, with the current-mode holder as static state on the enum itself (`getCurrent()`, `setCurrent()`, `cycleCurrent()`) rather than a separate class — kept minimal. `./gradlew build` passes.
4. DONE. Added `client/mixin/RecipeBookWidgetMixin.java`, registered in `recipebooktabs.client.mixins.json`. Uses `@ModifyVariable` on `refreshResults` targeting `RecipeBookResults.setResults(List, Z)` INVOKE, `ordinal = 1` (the 2nd `List`-typed local at that point, i.e. `list2` — `list` is ordinal 0), to `removeIf` collections not matching `FilterMode.getCurrent()` via the task-2 accessor chain. `./gradlew build` passes; `runClient` boots to main menu with no Mixin apply/transform errors in the log. Verified live: user opened the crafting menu in a running dev client, `run/logs/latest.log` shows no Mixin apply/transform errors or exceptions with `RecipeBookWidget` classloaded and `refreshResults` executing — confirms the `@ModifyVariable` target descriptor and ordinal are correct. (Filter itself is a no-op right now since `FilterMode` defaults to `ALL` and there's no way yet to change it — that's tasks 5/6.)
5. DONE — not needed. Verified in decompiled sources: recipe-book screens implement `RecipeBookProvider` (public interface, `getRecipeBookWidget()` + `refreshRecipeBook()`), and `RecipeBookWidget.refresh()` is already public and calls `refreshResults(false)` when the book is open (see task 1). No accessor/invoker mixin required — task 6's debug keybind can just call `((RecipeBookProvider) client.currentScreen).getRecipeBookWidget().refresh()` (guarded by an `instanceof` check) directly.
6. DONE — verified live in-game. First attempt used `KeyBinding` + `ClientTickEvents.END_CLIENT_TICK` polling (`wasPressed()`), which turned out to be structurally broken: `Keyboard.onKey` only calls `KeyBinding.setKeyPressed`/`onKeyPressed` when `client.currentScreen == null` — i.e. **regular KeyBindings never register a press while any screen, including the recipe book, is open.** User confirmed via live testing (pressed G repeatedly in the crafting screen, zero log lines).
   Fix: recipe-book screens (`CraftingScreen` etc., all `RecipeBookProvider`) forward raw `keyPressed(keyCode, scanCode, modifiers)` straight to `RecipeBookWidget.keyPressed`, bypassing that gate entirely. `CYCLE_FILTER_MODE_KEY` is now a public static field on `RecipeBookTabsClient` (still registered via `KeyBindingHelper`, so it's rebindable/shows in Controls); `RecipeBookWidgetMixin` gained a `@Shadow abstract void refresh()` + `@Inject(method = "keyPressed", at = "HEAD", cancellable = true)` that checks `CYCLE_FILTER_MODE_KEY.matchesKey(keyCode, scanCode)`, cycles `FilterMode`, calls `this.refresh()`, and cancels. Removed the dead `ClientTickEvents` listener.
   Verified live: user relaunched, pressed G repeatedly in the crafting recipe book; log shows clean `VANILLA → MODDED → ALL` cycling, and MODDED correctly emptied the recipe list (no mods with recipes loaded in this test world — matches the "test vanilla-only first" note below).
   Known minor caveat (not worth fixing for a temp debug key): if the search field has focus when G is pressed, a "g" character will also get typed into the search box — `keyPressed` and `charTyped` are separate GLFW callbacks, so cancelling one doesn't suppress the other.
7. DONE. `fabric.mod.json` `depends."fabric-api"` changed from `"*"` to `">=0.116.14+1.21.1"` (matches `fabric_api_version` in gradle.properties — the version this project builds and was tested against; real usage now exists via `KeyBindingHelper` from `fabric-key-binding-api-v1`). Verified live: `runClient` boots cleanly past Fabric Loader's dependency resolution stage with no `ModResolutionException`/version errors, mod initializes normally.
8. DONE. `LICENSE` already existed in repo root (MIT, tracked/committed since the initial template commit) — nothing to add. Its copyright line still had unfilled placeholders (`[year] [fullname]`); filled in as `2026 Brandon Pulera`.

## Roadmap (after Milestone 2)

* **M3 — UI / Tabs (\~6–10h):** three tab buttons on `RecipeBookWidget` styled to match vanilla, click handling wired to `FilterMode` + refresh. Remove/disable the debug keybind. Deliverable: three functional tabs.
* **M4 — Integration (\~4–6h):** test vanilla + multiple modpacks, verify recipe counts and edge cases (incl. output-namespace classification), performance sanity check. Deliverable: stable, no crashes/regressions. Only after this testing may widening version bounds even be discussed.
* **M5 — Polish \& Release (\~3–5h):** optional config for default tab, README (must document the namespace classification rule) + changelog, publish to Modrinth and CurseForge as v1.0.0.

