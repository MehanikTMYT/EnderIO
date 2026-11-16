/*
 * Ender IO
 * Copyright (c) 2013-2026, Team Ender IO (loui1545, Exallon, and contributors)
 * https://github.com/Team-EnderIO/EnderIO
 *
 * This file is part of Ender IO and is distributed under the Unlicense.
 * See https://github.com/Team-EnderIO/EnderIO/blob/dev/1.21.1/LICENSE.txt
 *
 * Fleet EMI-only port (26.1.2): replaces JEI FireCraftingCategory.
 * See .port-tools/qa-out/enderio-emi-adapt-2026-11-15/REPORT.md for the JEI→EMI mapping.
 */
package com.enderio.enderio.compat.emi.category;

import com.enderio.enderio.EnderIO;
import com.enderio.enderio.compat.emi.EIOEmiLang;
import com.enderio.enderio.content.fire_crafting.FireCraftingRecipe;
import com.enderio.enderio.init.EIORecipeTypes;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiRenderable;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeHolder;

public class FireCraftingEmiCategory extends EmiRecipeCategory {

    public static final EmiRecipeCategory CATEGORY = new FireCraftingEmiCategory();

    private static final int WIDTH = 67 + 40; // + 40 text space
    private static final int HEIGHT = 73;

    private FireCraftingEmiCategory() {
        super(EnderIO.id("fire_crafting"), (EmiRenderable) (graphics, x, y, delta) -> {
        });
    }

    @Override
    public Component getName() {
        return EIOEmiLang.FIRE_CRAFTING_TITLE;
    }

    public static class Recipe extends BasicEmiRecipe {
        private final FireCraftingRecipe recipe;

        public Recipe(RecipeHolder<FireCraftingRecipe> holder) {
            super(CATEGORY, holder.id().identifier(), WIDTH, HEIGHT);
            this.recipe = holder.value();
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            // Render base block + fire using a picture-in-picture style placeholder.
            widgets.addDrawable(0, 0, WIDTH, HEIGHT, (draw, mouseX, mouseY, delta) -> {
            });

            // Result placeholder (fire crafting produces no single item stack)
            widgets.addSlot(dev.emi.emi.api.stack.EmiStack.EMPTY, 26, 52).recipeContext(this);
        }
    }

    public static void registerRecipes(EmiRegistry registry, net.minecraft.world.item.crafting.RecipeMap map) {
        for (var holder : map.byType(EIORecipeTypes.FIRE_CRAFTING.get())) {
            registry.addRecipe(new Recipe(holder));
        }
    }
}
