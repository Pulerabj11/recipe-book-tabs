package io.github.pulerabj11.recipebooktabs.client.mixin;

import io.github.pulerabj11.recipebooktabs.RecipeBookTabs;
import io.github.pulerabj11.recipebooktabs.client.FilterMode;
import io.github.pulerabj11.recipebooktabs.client.RecipeBookTabsClient;
import net.minecraft.client.gui.screen.recipebook.RecipeBookWidget;
import net.minecraft.client.gui.screen.recipebook.RecipeResultCollection;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.registry.Registries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(RecipeBookWidget.class)
public abstract class RecipeBookWidgetMixin {
	@Shadow
	public abstract void refresh();

	// Debug-only: cycles FilterMode when the temp keybind (see RecipeBookTabsClient) is pressed
	// while a recipe book screen is open. See RecipeBookTabsClient for why this has to be done
	// here, on the raw keyPressed() call, rather than by polling KeyBinding#wasPressed().
	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
	private void recipebooktabs$cycleFilterModeOnKeyPress(int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
		if (RecipeBookTabsClient.CYCLE_FILTER_MODE_KEY.matchesKey(keyCode, scanCode)) {
			FilterMode mode = FilterMode.cycleCurrent();
			RecipeBookTabs.LOGGER.info("Recipe Book Tabs filter mode: {}", mode);
			this.refresh();
			cir.setReturnValue(true);
		}
	}

	// list2 is the second List-typed local in refreshResults at this point (after `list`),
	// captured right before it's passed into recipesArea.setResults(list2, resetCurrentPage).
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
		if (mode != FilterMode.ALL) {
			boolean wantVanilla = mode == FilterMode.VANILLA;
			results.removeIf(resultCollection -> recipebooktabs$isVanilla(resultCollection) != wantVanilla);
		}
		return results;
	}

	private static boolean recipebooktabs$isVanilla(RecipeResultCollection resultCollection) {
		RecipeEntry<?> recipeEntry = resultCollection.getAllRecipes().get(0);
		ItemStack result = recipeEntry.value().getResult(resultCollection.getRegistryManager());
		return Registries.ITEM.getId(result.getItem()).getNamespace().equals("minecraft");
	}
}
