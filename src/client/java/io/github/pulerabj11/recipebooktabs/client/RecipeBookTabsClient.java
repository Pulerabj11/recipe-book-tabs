package io.github.pulerabj11.recipebooktabs.client;

import io.github.pulerabj11.recipebooktabs.RecipeBookTabs;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class RecipeBookTabsClient implements ClientModInitializer {
	// Temporary debug keybind for Milestone 2 — cycles FilterMode with no UI.
	// Remove once Milestone 3 adds real tab buttons.
	// Static field (not a local var) so RecipeBookWidgetMixin can read it. It's read there
	// instead of polled via KeyBinding#wasPressed() on the client tick, because Keyboard.onKey
	// only calls KeyBinding.setKeyPressed/onKeyPressed when client.currentScreen == null —
	// i.e. never while the recipe book screen we actually care about is open. The recipe book
	// screens forward raw keyPressed() calls to RecipeBookWidget directly, bypassing that gate,
	// so that's where this key's matchesKey() check has to live instead.
	public static final KeyBinding CYCLE_FILTER_MODE_KEY = KeyBindingHelper.registerKeyBinding(
		new KeyBinding("key.recipebooktabs.cycle_filter_mode", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, KeyBinding.MISC_CATEGORY)
	);

	@Override
	public void onInitializeClient() {
		RecipeBookTabs.LOGGER.info("Recipe Book Tabs client initialized");
	}
}