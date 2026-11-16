/*
 * Ender IO
 * Copyright (c) 2013-2026, Team Ender IO (loui1545, Exallon, and contributors)
 * https://github.com/Team-EnderIO/EnderIO
 *
 * This file is part of Ender IO and is distributed under the Unlicense.
 * See https://github.com/Team-EnderIO/EnderIO/blob/dev/1.21.1/LICENSE.txt
 *
 * Fleet EMI-only port (26.1.2): replaces JEI AlloySmeltingCategory.
 * See .port-tools/qa-out/enderio-emi-adapt-2026-11-15/REPORT.md for the JEI→EMI mapping.
 */
package com.enderio.enderio.compat.emi.category;

import com.enderio.core.common.util.IngredientUtility;
import com.enderio.enderio.EnderIO;
import com.enderio.enderio.compat.emi.EIOEmiLang;
import com.enderio.enderio.compat.emi.util.EioEmiRecipe;
import com.enderio.enderio.content.machines.alloy.AlloySmeltingRecipe;
import com.enderio.enderio.init.EIOBlocks;
import com.enderio.enderio.init.EIORecipeTypes;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiRenderable;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.List;

public class AlloySmeltingEmiCategory extends EmiRecipeCategory {

    public static final EmiRecipeCategory CATEGORY = new AlloySmeltingEmiCategory();

    private static final int WIDTH = 67 + 40; // + 40 text space
    private static final int HEIGHT = 73;

    private AlloySmeltingEmiCategory() {
        super(EnderIO.id("alloy_smelting"), (EmiRenderable) (graphics, x, y, delta) -> {
            // Icon rendered by the slot below; no separate icon render needed here.
        }, EmiStack.of(new ItemStack(EIOBlocks.ALLOY_SMELTER.get())));
    }

    @Override
    public Component getName() {
        return EIOEmiLang.ALLOY_SMELTING_TITLE;
    }

    public static class Recipe extends EioEmiRecipe<RecipeHolder<AlloySmeltingRecipe>> {

        public Recipe(RecipeHolder<AlloySmeltingRecipe> recipe) {
            super(CATEGORY, recipe.id().identifier(), WIDTH, HEIGHT, recipe);
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            List<net.neoforged.neoforge.common.crafting.SizedIngredient> inputs = data.value().inputs();

            if (!inputs.isEmpty()) {
                widgets.addSlot(EmiIngredient.of(IngredientUtility.getItemStacks(inputs.get(0)).stream()
                        .map(EmiStack::of).toList()), 1, 11);
            }
            if (inputs.size() > 1) {
                widgets.addSlot(EmiIngredient.of(IngredientUtility.getItemStacks(inputs.get(1)).stream()
                        .map(EmiStack::of).toList()), 26, 1);
            }
            if (inputs.size() > 2) {
                widgets.addSlot(EmiIngredient.of(IngredientUtility.getItemStacks(inputs.get(2)).stream()
                        .map(EmiStack::of).toList()), 50, 11);
            }

            widgets.addSlot(EmiStack.of(com.enderio.enderio.compat.emi.util.RecipeUtil.getResultStacks(data)
                    .getFirst().getItem()), 26, 52).recipeContext(this);

            addEnergyText(widgets, data, 60, 50);
        }
    }

    public static void registerRecipes(EmiRegistry registry, net.minecraft.world.item.crafting.RecipeMap map) {
        for (var holder : map.byType(EIORecipeTypes.ALLOY_SMELTING.get())) {
            registry.addRecipe(new Recipe(holder));
        }
    }
}
