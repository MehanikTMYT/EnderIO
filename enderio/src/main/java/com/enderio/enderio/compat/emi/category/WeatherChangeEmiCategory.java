/*
 * Ender IO
 * Copyright (c) 2013-2026, Team Ender IO (loui1545, Exallon, and contributors)
 * https://github.com/Team-EnderIO/EnderIO
 *
 * This file is part of Ender IO and is distributed under the Unlicense.
 * See https://github.com/Team-EnderIO/EnderIO/blob/dev/1.21.1/LICENSE.txt
 *
 * Fleet EMI-only port (26.1.2): replaces JEI WeatherChangeCategory.
 * See .port-tools/qa-out/enderio-emi-adapt-2026-11-15/REPORT.md for the JEI→EMI mapping.
 */
package com.enderio.enderio.compat.emi.category;

import com.enderio.enderio.EnderIO;
import com.enderio.enderio.client.content.machines.gui.screen.WeatherObeliskScreen;
import com.enderio.enderio.compat.emi.EIOEmiLang;
import com.enderio.enderio.compat.emi.util.EioEmiRecipe;
import com.enderio.enderio.content.machines.obelisks.weather.WeatherChangeRecipe;
import com.enderio.enderio.content.machines.obelisks.weather.WeatherObeliskBlockEntity;
import com.enderio.enderio.init.EIOBlocks;
import com.enderio.enderio.init.EIORecipeTypes;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiRenderable;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.List;

public class WeatherChangeEmiCategory extends EmiRecipeCategory {

    public static final EmiRecipeCategory CATEGORY = new WeatherChangeEmiCategory();

    private static final int WIDTH = 120;
    private static final int HEIGHT = 76;

    private WeatherChangeEmiCategory() {
        super(EnderIO.id("weather_change"), (EmiRenderable) (graphics, x, y, delta) -> {
        });
    }

    @Override
    public Component getName() {
        return EIOEmiLang.WEATHER_CHANGE_TITLE;
    }

    public static class Recipe extends EioEmiRecipe<RecipeHolder<WeatherChangeRecipe>> {

        public Recipe(RecipeHolder<WeatherChangeRecipe> recipe) {
            super(CATEGORY, recipe.id().identifier(), WIDTH, HEIGHT, recipe);
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            var recipeValue = data.value();

            // Firework rocket input
            widgets.addSlot(EmiStack.of(new ItemStack(Items.FIREWORK_ROCKET)), 62, 7);

            // Input fluid
            widgets.addTank(EmiStack.of(recipeValue.fluid().fluid().value(), recipeValue.fluid().amount()), 4, 7, 16, 16, WeatherObeliskBlockEntity.TANK_CAPACITY);        }
    }

    public static void registerRecipes(EmiRegistry registry, net.minecraft.world.item.crafting.RecipeMap map) {
        for (var holder : map.byType(EIORecipeTypes.WEATHER_CHANGE.get())) {
            registry.addRecipe(new Recipe(holder));
        }
    }

    @SuppressWarnings("unused")
    private static void unused(WeatherObeliskScreen s, ItemStack i, GuiGraphicsExtractor g) {}
}
