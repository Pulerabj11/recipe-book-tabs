package io.github.pulerabj11.recipebooktabs.client;

import io.github.pulerabj11.recipebooktabs.RecipeBookTabs;
import net.fabricmc.api.ClientModInitializer;

public class RecipeBookTabsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		RecipeBookTabs.LOGGER.info("Recipe Book Tabs client initialized");
	}
}