package io.github.pulerabj11.recipebooktabs.client.mixin;

import io.github.pulerabj11.recipebooktabs.client.FilterMode;
import io.github.pulerabj11.recipebooktabs.client.FilterTabButton;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.recipebook.RecipeBookWidget;
import net.minecraft.client.gui.screen.recipebook.RecipeResultCollection;
import net.minecraft.client.recipebook.ClientRecipeBook;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.RecipeMatcher;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import net.minecraft.screen.AbstractRecipeScreenHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.ListIterator;

@Mixin(RecipeBookWidget.class)
public abstract class RecipeBookWidgetMixin {
	@Shadow
	public abstract void refresh();

	@Shadow
	public abstract boolean isOpen();

	@Shadow
	private int leftOffset;

	@Shadow
	private int parentWidth;

	@Shadow
	private int parentHeight;

	@Shadow
	private ClientRecipeBook recipeBook;

	@Shadow
	private final RecipeMatcher recipeFinder = new RecipeMatcher();

	@Shadow
	protected AbstractRecipeScreenHandler<?, ?> craftingScreenHandler;

	// Fixed set of All/Vanilla/Modded tabs, rebuilt (and re-toggled to the current FilterMode)
	// every reset() the same way vanilla rebuilds its own tabButtons list — see reset() facts.
	private final List<FilterTabButton> recipebooktabs$filterTabs = new ArrayList<>();

	@Inject(method = "reset", at = @At("TAIL"))
	private void recipebooktabs$rebuildFilterTabs(CallbackInfo ci) {
		this.recipebooktabs$filterTabs.clear();
		for (FilterMode mode : FilterMode.values()) {
			this.recipebooktabs$filterTabs.add(new FilterTabButton(mode));
		}

		// Same i/j formula RecipeBookWidget itself uses (see M3 task 2 findings); the row sits
		// directly above the book panel, flush with its top edge, spanning the panel's full width.
		int i = (this.parentWidth - 147) / 2 - this.leftOffset;
		int j = (this.parentHeight - 166) / 2;
		int x = i;
		int y = j - FilterTabButton.HEIGHT;
		for (FilterTabButton tab : this.recipebooktabs$filterTabs) {
			tab.setPosition(x, y);
			x += FilterTabButton.WIDTH;
		}
	}

	@Inject(method = "render", at = @At("TAIL"))
	private void recipebooktabs$renderFilterTabs(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if (!this.isOpen()) {
			return;
		}

		// Matches the z=100 translate RecipeBookWidget.render() wraps itself in, so our tabs
		// sit at the same depth as the rest of the book instead of behind/in front of it.
		context.getMatrices().push();
		context.getMatrices().translate(0.0F, 0.0F, 100.0F);
		for (FilterTabButton tab : this.recipebooktabs$filterTabs) {
			tab.render(context, mouseX, mouseY, delta);
		}
		context.getMatrices().pop();
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void recipebooktabs$clickFilterTabs(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
		if (!this.isOpen()) {
			return;
		}

		for (FilterTabButton tab : this.recipebooktabs$filterTabs) {
			if (tab.mouseClicked(mouseX, mouseY, button)) {
				if (FilterMode.getCurrent() != tab.getMode()) {
					FilterMode.setCurrent(tab.getMode());
					for (FilterTabButton other : this.recipebooktabs$filterTabs) {
						other.setToggled(other == tab);
					}
					this.refresh();
				}
				cir.setReturnValue(true);
				return;
			}
		}
	}

	// list2 is the second List-typed local in refreshResults at this point (after `list`),
	// captured right before it's passed into recipesArea.setResults(list2, resetCurrentPage).
	//
	// MUST mutate `results` in place (ListIterator#set/remove) and return the same reference —
	// never build/return a different List instance. At this INVOKE injection point the argument
	// is already on the stack, so a @ModifyVariable that returns a new list may silently have no
	// effect. See Project_Plan/Bug_Mixed_Namespace_Collections_Plan.md §5.1.
	@ModifyVariable(
		method = "refreshResults",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screen/recipebook/RecipeBookResults;setResults(Ljava/util/List;Z)V"
		),
		ordinal = 1
	)
	private List<RecipeResultCollection> recipebooktabs$filterByNamespace(List<RecipeResultCollection> results) {
		FilterMode mode = FilterMode.getCurrent();
		if (mode == FilterMode.ALL) {
			return results;
		}

		boolean wantVanilla = mode == FilterMode.VANILLA;
		ListIterator<RecipeResultCollection> it = results.listIterator();
		while (it.hasNext()) {
			RecipeResultCollection collection = it.next();
			DynamicRegistryManager registryManager = collection.getRegistryManager();

			boolean anyMatch = false;
			boolean allMatch = true;
			for (RecipeEntry<?> recipeEntry : collection.getAllRecipes()) {
				if (recipebooktabs$isVanilla(recipeEntry, registryManager) == wantVanilla) {
					anyMatch = true;
				} else {
					allMatch = false;
				}
			}

			if (!anyMatch) {
				// Homogeneous, doesn't belong on this tab at all.
				it.remove();
			} else if (!allMatch) {
				// Mixed-namespace collection (see Bug_Mixed_Namespace_Collections_Plan.md) — a
				// vanilla-convention recipe `group` string shared with a mod recipe, e.g. wooden
				// fences. Split it into a fresh collection containing only this tab's recipes.
				RecipeResultCollection replacement = recipebooktabs$buildMixedReplacement(collection, registryManager, wantVanilla);
				if (replacement == null) {
					it.remove();
				} else {
					it.set(replacement);
				}
			}
			// else: homogeneous and fully matches this tab — leave the original object in place
			// by reference. Fast path, no allocation; byte-identical to pre-fix behavior.
		}

		return results;
	}

	// Builds a fresh RecipeResultCollection containing only the recipes from `source` that match
	// `wantVanilla`. `source` itself is left untouched — vanilla's own list may hold onto it, and
	// getAllRecipes() is immutable anyway. Returns null if nothing would end up in the result
	// (never emits an empty collection — see the M4 crash-safety invariant this fix must not break).
	private RecipeResultCollection recipebooktabs$buildMixedReplacement(
		RecipeResultCollection source, DynamicRegistryManager registryManager, boolean wantVanilla
	) {
		List<RecipeEntry<?>> kept = new ArrayList<>();
		for (RecipeEntry<?> recipeEntry : source.getAllRecipes()) {
			if (recipebooktabs$isVanilla(recipeEntry, registryManager) == wantVanilla) {
				kept.add(recipeEntry);
			}
		}
		if (kept.isEmpty()) {
			return null;
		}

		RecipeResultCollection replacement = new RecipeResultCollection(registryManager, kept);

		// Vanilla populates these on the *original* collection objects earlier in refreshResults,
		// before our injection point — a freshly-built replacement starts with neither set, so we
		// have to call both ourselves. They are independent: initialize() drives isInitialized(),
		// computeCraftables() drives hasFittingRecipes()/hasCraftableRecipes(); one does not imply
		// the other (see task 1 findings — the plan originally got this wrong).
		replacement.initialize(this.recipeBook);
		replacement.computeCraftables(
			this.recipeFinder,
			this.craftingScreenHandler.getCraftingWidth(),
			this.craftingScreenHandler.getCraftingHeight(),
			this.recipeBook
		);

		// Re-apply the same removeIf predicates vanilla's own refreshResults ran on the original
		// collections before our injection point — the replacement bypassed all of them.
		if (!replacement.isInitialized() || !replacement.hasFittingRecipes()) {
			return null;
		}
		if (this.recipeBook.isFilteringCraftable(this.craftingScreenHandler) && !replacement.hasCraftableRecipes()) {
			return null;
		}

		return replacement;
	}

	private static boolean recipebooktabs$isVanilla(RecipeEntry<?> recipeEntry, DynamicRegistryManager registryManager) {
		ItemStack result = recipeEntry.value().getResult(registryManager);
		return Registries.ITEM.getId(result.getItem()).getNamespace().equals("minecraft");
	}
}
