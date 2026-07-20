package io.github.pulerabj11.recipebooktabs.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.pulerabj11.recipebooktabs.RecipeBookTabs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ButtonTextures;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ToggleButtonWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * Top-edge filter tab (All / Vanilla / Modded). Mirrors {@code RecipeGroupButtonWidget}'s
 * ToggleButtonWidget-based approach, but rotated: rounded top corners / flush bottom edge,
 * and icon + text label side by side instead of icon-only.
 */
public class FilterTabButton extends ToggleButtonWidget {
	public static final int WIDTH = 49;
	public static final int HEIGHT = 18;

	private static final ButtonTextures TEXTURES = new ButtonTextures(
		RecipeBookTabs.id("recipe_book_tabs/tab"),
		RecipeBookTabs.id("recipe_book_tabs/tab_selected")
	);

	private static final int LABEL_COLOR = 0x404040;

	private final FilterMode mode;
	private final ItemStack icon;

	public FilterTabButton(FilterMode mode) {
		super(0, 0, WIDTH, HEIGHT, mode == FilterMode.getCurrent());
		this.mode = mode;
		this.icon = new ItemStack(iconItem(mode));
		this.setTextures(TEXTURES);
		Text label = label(mode);
		this.setMessage(label);
		this.setTooltip(Tooltip.of(label));
	}

	public FilterMode getMode() {
		return this.mode;
	}

	@Override
	public void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
		if (this.textures == null) {
			return;
		}

		// Selected tab pops toward the viewer, away from the book panel below it —
		// same idea as RecipeGroupButtonWidget's x -= 2, just on the perpendicular axis
		// since our tabs sit above the book instead of to its left.
		int y = this.getY();
		if (this.toggled) {
			y -= 2;
		}

		RenderSystem.disableDepthTest();
		Identifier texture = this.textures.get(true, this.toggled);
		context.drawGuiTexture(texture, this.getX(), y, this.width, this.height);
		RenderSystem.enableDepthTest();

		int iconX = this.getX() + 2;
		int iconY = y + 1;
		context.drawItemWithoutEntity(this.icon, iconX, iconY);

		MinecraftClient client = MinecraftClient.getInstance();
		int textStartX = iconX + 18;
		int textEndX = this.getX() + this.width - 2;
		drawScrollableText(context, client.textRenderer, this.getMessage(), textStartX, y, textEndX, y + this.height, LABEL_COLOR);
	}

	private static Text label(FilterMode mode) {
		return switch (mode) {
			case ALL -> Text.translatable("recipebooktabs.tab.all");
			case VANILLA -> Text.translatable("recipebooktabs.tab.vanilla");
			case MODDED -> Text.translatable("recipebooktabs.tab.modded");
		};
	}

	private static Item iconItem(FilterMode mode) {
		return switch (mode) {
			case ALL -> Items.CRAFTING_TABLE;
			case VANILLA -> Items.GRASS_BLOCK;
			case MODDED -> Items.STONE_BRICKS;
		};
	}
}
