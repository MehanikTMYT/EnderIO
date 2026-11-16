/*
 * Ender IO
 * Copyright (c) 2013-2026, Team Ender IO (loui1545, Exallon, and contributors)
 * https://github.com/Team-EnderIO/EnderIO
 *
 * This file is part of Ender IO and is distributed under the Unlicense.
 * See https://github.com/Team-EnderIO/EnderIO/blob/dev/1.21.1/LICENSE.txt
 *
 * Fleet EMI-only port (26.1.2): replaces the historical JEI integration
 * (compat/jei + compat/jei_machines_to_merge, 46 classes) with this EMI layer.
 * See AGENTS.md p.1 (EMI-only) and .port-tools/qa-out/enderio-emi-adapt-2026-11-15/REPORT.md
 * for the full JEI→EMI mapping and the features documented as "no EMI equivalent".
 */
package com.enderio.enderio.compat.emi;

import com.enderio.enderio.EnderIO;
import com.enderio.enderio.compat.emi.category.AlloySmeltingEmiCategory;
import com.enderio.enderio.compat.emi.category.EnchanterEmiCategory;
import com.enderio.enderio.compat.emi.category.FireCraftingEmiCategory;
import com.enderio.enderio.compat.emi.category.SagMillEmiCategory;
import com.enderio.enderio.compat.emi.category.SlicingEmiCategory;
import com.enderio.enderio.compat.emi.category.SoulBindingEmiCategory;
import com.enderio.enderio.compat.emi.category.SoulEngineEmiCategory;
import com.enderio.enderio.compat.emi.category.TankEmiCategory;
import com.enderio.enderio.compat.emi.category.VATEmiCategory;
import com.enderio.enderio.compat.emi.category.WeatherChangeEmiCategory;
import com.enderio.enderio.content.machines.alloy.AlloySmeltingRecipe;
import com.enderio.enderio.content.machines.sag_mill.SagMillingRecipe;
import com.enderio.enderio.content.machines.slicer.SlicingRecipe;
import com.enderio.enderio.content.machines.soul_binder.SoulBindingRecipe;
import com.enderio.enderio.content.machines.vat.FermentingRecipe;
import com.enderio.enderio.content.storage.fluid_tank.TankRecipe;
import com.enderio.enderio.content.machines.obelisks.weather.WeatherChangeRecipe;
import com.enderio.enderio.init.EIOBlocks;
import com.enderio.enderio.init.EIORecipeTypes;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.function.Function;
@EmiEntrypoint
public class EIOEmiPlugin implements EmiPlugin {

    @Override
    public void register(EmiRegistry registry) {
        // --- Recipe categories ---
        registry.addCategory(AlloySmeltingEmiCategory.CATEGORY);
        registry.addCategory(EnchanterEmiCategory.CATEGORY);
        registry.addCategory(SagMillEmiCategory.CATEGORY);
        registry.addCategory(SlicingEmiCategory.CATEGORY);
        registry.addCategory(SoulBindingEmiCategory.CATEGORY);
        registry.addCategory(SoulEngineEmiCategory.CATEGORY);
        registry.addCategory(TankEmiCategory.CATEGORY);
        registry.addCategory(VATEmiCategory.CATEGORY);
        registry.addCategory(WeatherChangeEmiCategory.CATEGORY);
        registry.addCategory(FireCraftingEmiCategory.CATEGORY);

        // --- Workstations (machines that host each category) ---
        registry.addWorkstation(AlloySmeltingEmiCategory.CATEGORY, EmiStack.of(EIOBlocks.ALLOY_SMELTER.get()));
        registry.addWorkstation(EnchanterEmiCategory.CATEGORY, EmiStack.of(EIOBlocks.ENCHANTER.get()));
        registry.addWorkstation(SagMillEmiCategory.CATEGORY, EmiStack.of(EIOBlocks.SAG_MILL.get()));
        registry.addWorkstation(SlicingEmiCategory.CATEGORY, EmiStack.of(EIOBlocks.SLICE_AND_SPLICE.get()));
        registry.addWorkstation(SoulBindingEmiCategory.CATEGORY, EmiStack.of(EIOBlocks.SOUL_BINDER.get()));
        registry.addWorkstation(SoulEngineEmiCategory.CATEGORY, EmiStack.of(EIOBlocks.SOUL_ENGINE.get()));
        registry.addWorkstation(TankEmiCategory.CATEGORY, EmiStack.of(EIOBlocks.FLUID_TANK.get()));
        registry.addWorkstation(TankEmiCategory.CATEGORY, EmiStack.of(EIOBlocks.PRESSURIZED_FLUID_TANK.get()));
        registry.addWorkstation(VATEmiCategory.CATEGORY, EmiStack.of(EIOBlocks.VAT.get()));
        registry.addWorkstation(WeatherChangeEmiCategory.CATEGORY, EmiStack.of(EIOBlocks.WEATHER_OBELISK.get()));
        // Fire crafting has no single machine block (uses any heat source); no workstation registered.

        RecipeMap map = registry.getRecipeMap();

        // Machine recipes: one EMI recipe per RecipeHolder of a given type.
        registerByType(registry, map, EIORecipeTypes.ALLOY_SMELTING.get(), h -> new AlloySmeltingEmiCategory.Recipe((RecipeHolder<AlloySmeltingRecipe>) h));
        registerByType(registry, map, EIORecipeTypes.SLICING.get(), h -> new SlicingEmiCategory.Recipe((RecipeHolder<SlicingRecipe>) h));
        registerByType(registry, map, EIORecipeTypes.SOUL_BINDING.get(), h -> new SoulBindingEmiCategory.Recipe((RecipeHolder<SoulBindingRecipe>) h));
        registerByType(registry, map, EIORecipeTypes.TANK.get(), h -> new TankEmiCategory.Recipe((RecipeHolder<TankRecipe>) h));
        registerByType(registry, map, EIORecipeTypes.VAT_FERMENTING.get(), h -> new VATEmiCategory.Recipe((RecipeHolder<FermentingRecipe>) h));
        registerByType(registry, map, EIORecipeTypes.WEATHER_CHANGE.get(), h -> new WeatherChangeEmiCategory.Recipe((RecipeHolder<WeatherChangeRecipe>) h));
        registerByType(registry, map, EIORecipeTypes.SAG_MILLING.get(), h -> new SagMillEmiCategory.Recipe((RecipeHolder<SagMillingRecipe>) h));

        // Enchanter: one EMI recipe per enchantment level (mirrors JEI WrappedEnchanterRecipe).
        EnchanterEmiCategory.registerRecipes(registry, map);

        // Fire crafting: special non-machine recipe type, iterated via the recipe map.
        FireCraftingEmiCategory.registerRecipes(registry, map);

        // Soul engine: data-driven soul recipes (not RecipeMap entries).
        SoulEngineEmiCategory.registerRecipes(registry);
    }

    /** Register all {@link RecipeHolder}s of a given recipe type as EMI recipes of one category. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private void registerByType(EmiRegistry registry,
            RecipeMap map, net.minecraft.world.item.crafting.RecipeType<?> type,
            java.util.function.Function recipeFactory) {
        java.util.Collection holders = map.byType((net.minecraft.world.item.crafting.RecipeType) type);
        for (Object holder : holders) {
            registry.addRecipe((EmiRecipe) recipeFactory.apply(holder));
        }
    }
}
