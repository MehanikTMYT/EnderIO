/*
 * Ender IO
 * Copyright (c) 2013-2026, Team Ender IO (loui1545, Exallon, and contributors)
 * https://github.com/Team-EnderIO/EnderIO
 *
 * This file is part of Ender IO and is distributed under the Unlicense.
 * See https://github.com/Team-EnderIO/EnderIO/blob/dev/1.21.1/LICENSE.txt
 *
 * Fleet EMI-only port (26.1.2): replaces JEI SagMillCategory.
 * See .port-tools/qa-out/enderio-emi-adapt-2026-11-15/REPORT.md for the JEI→EMI mapping.
 */
package com.enderio.enderio.compat.emi.category;

import com.enderio.core.common.util.TooltipUtil;
import com.enderio.core.common.util.IngredientUtility;
import com.enderio.enderio.EnderIO;
import com.enderio.enderio.api.components.GrindingBallData;
import com.enderio.enderio.compat.emi.EIOEmiLang;
import com.enderio.enderio.compat.emi.util.EioEmiRecipe;
import com.enderio.enderio.compat.emi.util.RecipeUtil;
import com.enderio.enderio.content.machines.sag_mill.SagMillingRecipe;
import com.enderio.enderio.foundation.lang.EIOCommonLang;
import com.enderio.enderio.init.EIOBlocks;
import com.enderio.enderio.init.EIORecipeTypes;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiRenderable;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class SagMillEmiCategory extends EmiRecipeCategory {

    public static final EmiRecipeCategory CATEGORY = new SagMillEmiCategory();

    private static final Identifier BG_TEXTURE = EnderIO.id("textures/gui/viewer/sag_mill.png");
    private static final int WIDTH = 123;
    private static final int HEIGHT = 65;

    private SagMillEmiCategory() {
        super(EnderIO.id("sag_milling"), (EmiRenderable) (graphics, x, y, delta) -> {
        });
    }

    @Override
    public Component getName() {
        return EIOEmiLang.SAG_MILL_TITLE;
    }

    public static class Recipe extends EioEmiRecipe<RecipeHolder<SagMillingRecipe>> {

        public Recipe(RecipeHolder<SagMillingRecipe> recipe) {
            super(CATEGORY, recipe.id().identifier(), WIDTH, HEIGHT, recipe);
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            var recipeValue = data.value();

            // Input ingredient slot
            widgets.addSlot(EmiIngredient.of(recipeValue.input()), 32, 1);

            // Grinding ball station slot
            if (recipeValue.bonusType().useGrindingBall()) {
                List<ItemStack> grindingBalls = BuiltInRegistries.ITEM
                    .getDataMap(GrindingBallData.DATA_MAP_TYPE)
                    .keySet()
                    .stream()
                    .map(BuiltInRegistries.ITEM::getValue)
                    .filter(Objects::nonNull)
                    .map(ItemStack::new)
                    .collect(Collectors.toList());
                widgets.addSlot(EmiIngredient.of(grindingBalls.stream().map(EmiStack::of).toList()), 74, 12);
            }

            // Output slots
            List<SagMillingRecipe.OutputItem> results = recipeValue.outputs();
            if (!results.isEmpty()) {
                addOutputSlot(widgets, results.get(0), 1, 48);
            }
            if (results.size() > 1) {
                addOutputSlot(widgets, results.get(1), 22, 48);
            }

            addEnergyText(widgets, data, 60, 50);
        }

        private static void addOutputSlot(WidgetHolder widgets, SagMillingRecipe.OutputItem output, int x, int y) {
            var stack = output.getItemStackTemplate().map(ItemStackTemplate::create).orElse(ItemStack.EMPTY);
            widgets.addSlot(EmiStack.of(stack), x, y);
        }
    }

    public static void registerRecipes(EmiRegistry registry, net.minecraft.world.item.crafting.RecipeMap map) {
        for (var holder : map.byType(EIORecipeTypes.SAG_MILLING.get())) {
            registry.addRecipe(new Recipe(holder));
        }
    }

    @SuppressWarnings("unused")
    private static void unused(TooltipUtil t, IngredientUtility u, EIOCommonLang l, GuiGraphicsExtractor g) {}
}
