/*
 * Ender IO
 * Copyright (c) 2013-2026, Team Ender IO (loui1545, Exallon, and contributors)
 * https://github.com/Team-EnderIO/EnderIO
 *
 * This file is part of Ender IO and is distributed under the Unlicense.
 * See https://github.com/Team-EnderIO/EnderIO/blob/dev/1.21.1/LICENSE.txt
 *
 * Fleet EMI-only port (26.1.2): replaces JEI SlicingRecipeCategory.
 * See .port-tools/qa-out/enderio-emi-adapt-2026-11-15/REPORT.md for the JEI→EMI mapping.
 */
package com.enderio.enderio.compat.emi.category;

import com.enderio.core.common.util.IngredientUtility;
import com.enderio.enderio.EnderIO;
import com.enderio.enderio.compat.emi.EIOEmiLang;
import com.enderio.enderio.compat.emi.util.EioEmiRecipe;
import com.enderio.enderio.compat.emi.util.RecipeUtil;
import com.enderio.enderio.content.machines.slicer.SlicingRecipe;
import com.enderio.enderio.init.EIOBlocks;
import com.enderio.enderio.init.EIORecipeTypes;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiRenderable;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.common.Tags;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class SlicingEmiCategory extends EmiRecipeCategory {

    public static final EmiRecipeCategory CATEGORY = new SlicingEmiCategory();

    public static final Identifier BG_TEXTURE = EnderIO.id("textures/gui/viewer/slice_and_splice.png");
    private static final int WIDTH = 108;
    private static final int HEIGHT = 60;

    private SlicingEmiCategory() {
        super(EnderIO.id("slicing"), (EmiRenderable) (graphics, x, y, delta) -> {
        });
    }

    @Override
    public Component getName() {
        return EIOEmiLang.SLICING_TITLE;
    }

    public static class Recipe extends EioEmiRecipe<RecipeHolder<SlicingRecipe>> {

        public Recipe(RecipeHolder<SlicingRecipe> recipe) {
            super(CATEGORY, recipe.id().identifier(), WIDTH, HEIGHT, recipe);
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            var recipeValue = data.value();

            // Tool slots
            var axes = Ingredient.of(BuiltInRegistries.ITEM.get(ItemTags.AXES).orElseThrow());
            var shears = Ingredient.of(BuiltInRegistries.ITEM.get(Tags.Items.TOOLS_SHEAR).orElseThrow());
            widgets.addSlot(EmiIngredient.of(axes), 11, 1);
            widgets.addSlot(EmiIngredient.of(shears), 29, 1);

            // Six input slots
            List<Ingredient> inputs = recipeValue.inputs();
            int[][] inputPos = { { 1, 25 }, { 19, 25 }, { 37, 25 }, { 1, 43 }, { 19, 43 }, { 37, 43 } };
            for (int i = 0; i < inputs.size() && i < inputPos.length; i++) {
                widgets.addSlot(EmiIngredient.of(inputs.get(i)), inputPos[i][0], inputPos[i][1]);
            }

            // Output
            var result = RecipeUtil.getResultStacks(data).get(0).getItem();
            widgets.addSlot(EmiStack.of(result), 91, 34).recipeContext(this);
        }
    }

    public static void registerRecipes(EmiRegistry registry, net.minecraft.world.item.crafting.RecipeMap map) {
        for (var holder : map.byType(EIORecipeTypes.SLICING.get())) {
            registry.addRecipe(new Recipe(holder));
        }
    }

    @SuppressWarnings("unused")
    private static void unused(IngredientUtility u, EIOBlocks b, TagKey<?> t, Objects o, Collectors c) {}
}
