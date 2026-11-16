/*
 * Ender IO
 * Copyright (c) 2013-2026, Team Ender IO (loui1545, Exallon, and contributors)
 * https://github.com/Team-EnderIO/EnderIO
 *
 * This file is part of Ender IO and is distributed under the Unlicense.
 * See https://github.com/Team-EnderIO/EnderIO/blob/dev/1.21.1/LICENSE.txt
 *
 * Fleet EMI-only port (26.1.2): replaces JEI VATCategory.
 * See .port-tools/qa-out/enderio-emi-adapt-2026-11-15/REPORT.md for the JEI→EMI mapping.
 */
package com.enderio.enderio.compat.emi.category;

import com.enderio.enderio.EnderIO;
import com.enderio.enderio.compat.emi.EIOEmiLang;
import com.enderio.enderio.compat.emi.util.EioEmiRecipe;
import com.enderio.enderio.content.machines.vat.FermentingRecipe;
import com.enderio.enderio.content.machines.vat.VatBlockEntity;
import com.enderio.enderio.foundation.datamap.VatReagent;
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
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.List;

public class VATEmiCategory extends EmiRecipeCategory {

    public static final EmiRecipeCategory CATEGORY = new VATEmiCategory();

    private static final int WIDTH = 120;
    private static final int HEIGHT = 53;

    private VATEmiCategory() {
        super(EnderIO.id("vat_fermenting"), (EmiRenderable) (graphics, x, y, delta) -> {
        });
    }

    @Override
    public Component getName() {
        return EIOEmiLang.VAT_TITLE;
    }

    public static class Recipe extends EioEmiRecipe<RecipeHolder<FermentingRecipe>> {

        public Recipe(RecipeHolder<FermentingRecipe> recipe) {
            super(CATEGORY, recipe.id().identifier(), WIDTH, HEIGHT, recipe);
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            var recipeValue = data.value();

            // Two reagent input slots
            widgets.addSlot(EmiIngredient.of(recipeValue.firstReagent()), 28, 2);
            widgets.addSlot(EmiIngredient.of(recipeValue.secondReagent()), 77, 2);

            // Input fluid slot
            for (var fluid : recipeValue.input().ingredient().fluids()) {
                widgets.addTank(EmiIngredient.of(List.of(EmiStack.of(fluid.value()))), 2, 2, 16, 16,
                        VatBlockEntity.TANK_CAPACITY);
            }

            // Output fluid slot
            widgets.addTank(EmiIngredient.of(List.of(EmiStack.of(recipeValue.output().fluid().value(),
                    recipeValue.output().amount()))), 104, 2, 16, 16, VatBlockEntity.TANK_CAPACITY);
        }
    }

    public static void registerRecipes(EmiRegistry registry, net.minecraft.world.item.crafting.RecipeMap map) {
        for (var holder : map.byType(EIORecipeTypes.VAT_FERMENTING.get())) {
            registry.addRecipe(new Recipe(holder));
        }
    }

    public static double getModifier(ItemStack stack, TagKey<Item> reagent) {
        var map = stack.typeHolder().getData(VatReagent.DATA_MAP);
        if (map != null) {
            return map.getOrDefault(reagent, 1D);
        }
        return 1;
    }
}
