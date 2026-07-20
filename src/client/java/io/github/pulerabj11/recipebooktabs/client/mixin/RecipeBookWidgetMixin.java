package io.github.pulerabj11.recipebooktabs.client.mixin;

import io.github.pulerabj11.recipebooktabs.client.FilterMode;
import io.github.pulerabj11.recipebooktabs.client.FilterTabButton;
import net.minecraft.client.gui.DrawContext;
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
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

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
