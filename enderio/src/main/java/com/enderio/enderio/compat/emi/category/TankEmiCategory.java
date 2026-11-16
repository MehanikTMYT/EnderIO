/*
 * Ender IO
 * Copyright (c) 2013-2026, Team Ender IO (loui1545, Exallon, and contributors)
 * https://github.com/Team-EnderIO/EnderIO
 *
 * This file is part of Ender IO and is distributed under the Unlicense.
 * See https://github.com/Team-EnderIO/EnderIO/blob/dev/1.21.1/LICENSE.txt
 *
 * Fleet EMI-only port (26.1.2): replaces JEI TankCategory.
 * See .port-tools/qa-out/enderio-emi-adapt-2026-11-15/REPORT.md for the JEI→EMI mapping.
 */
package com.enderio.enderio.compat.emi.category;

import com.enderio.enderio.EnderIO;
import com.enderio.enderio.client.content.machines.gui.screen.FluidTankScreen;
import com.enderio.enderio.compat.emi.EIOEmiLang;
import com.enderio.enderio.compat.emi.util.EioEmiRecipe;
import com.enderio.enderio.content.storage.fluid_tank.TankRecipe;
import com.enderio.enderio.foundation.util.SizedFluidIngredientHelper;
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
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;

public class TankEmiCategory extends EmiRecipeCategory {

    public static final EmiRecipeCategory CATEGORY = new TankEmiCategory();

    private static final int WIDTH = 94;
    private static final int HEIGHT = 53;

    private TankEmiCategory() {
        super(EnderIO.id("tank"), (EmiRenderable) (graphics, x, y, delta) -> {
        });
    }

    @Override
    public Component getName() {
        return EIOEmiLang.TANK_TITLE;
    }

    public static class Recipe extends EioEmiRecipe<RecipeHolder<TankRecipe>> {

        public Recipe(RecipeHolder<TankRecipe> recipe) {
            super(CATEGORY, recipe.id().identifier(), WIDTH, HEIGHT, recipe);
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            var recipeValue = data.value();
            var mode = recipeValue.mode();
            List<FluidStack> fluidStacks = SizedFluidIngredientHelper.getFluidStacksInPreferredOrder(recipeValue.fluid())
                .stream()
                .map(fluid -> new FluidStack(fluid.value(), recipeValue.fluid().amount()))
                .toList();

            if (mode == TankRecipe.Mode.EMPTY) {
                // Input item, output item, output fluid
                widgets.addSlot(EmiIngredient.of(recipeValue.input()), 3, 3);
                widgets.addSlot(EmiStack.of(recipeValue.output().create()), 3, 34);
                widgets.addTank(EmiIngredient.of(fluidStacks.stream()
                        .map(fs -> EmiStack.of(fs.getFluid(), fs.getAmount())).toList()), 39, 3, 16, 16, 0);
            } else if (mode == TankRecipe.Mode.FILL) {
                // Input item, output item, input fluid
                widgets.addSlot(EmiIngredient.of(recipeValue.input()), 75, 3);
                widgets.addSlot(EmiStack.of(recipeValue.output().create()), 75, 34);
                widgets.addTank(EmiIngredient.of(fluidStacks.stream()
                        .map(fs -> EmiStack.of(fs.getFluid(), fs.getAmount())).toList()), 39, 3, 16, 16, 0);
            }
        }
    }

    public static void registerRecipes(EmiRegistry registry, net.minecraft.world.item.crafting.RecipeMap map) {
        for (var holder : map.byType(EIORecipeTypes.TANK.get())) {
            registry.addRecipe(new Recipe(holder));
        }
    }

    @SuppressWarnings("unused")
    private static void unused(FluidTankScreen s, FluidStack f, GuiGraphicsExtractor g) {}
}
