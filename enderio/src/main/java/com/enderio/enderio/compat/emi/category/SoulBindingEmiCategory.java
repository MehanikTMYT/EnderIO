/*
 * Ender IO
 * Copyright (c) 2013-2026, Team Ender IO (loui1545, Exallon, and contributors)
 * https://github.com/Team-EnderIO/EnderIO
 *
 * This file is part of Ender IO and is distributed under the Unlicense.
 * See https://github.com/Team-EnderIO/EnderIO/blob/dev/1.21.1/LICENSE.txt
 *
 * Fleet EMI-only port (26.1.2): replaces JEI SoulBindingCategory.
 * See .port-tools/qa-out/enderio-emi-adapt-2026-11-15/REPORT.md for the JEI→EMI mapping.
 */
package com.enderio.enderio.compat.emi.category;

import com.enderio.enderio.EnderIO;
import com.enderio.enderio.api.soul.Soul;
import com.enderio.enderio.api.soul.SoulBoundUtils;
import com.enderio.enderio.client.content.machines.gui.screen.SoulBinderScreen;
import com.enderio.enderio.compat.emi.EIOEmiLang;
import com.enderio.enderio.compat.emi.util.EioEmiRecipe;
import com.enderio.enderio.content.machines.soul_binder.SoulBindingRecipe;
import com.enderio.enderio.content.tools.vials.SoulVialItem;
import com.enderio.enderio.foundation.souldata.SoulData;
import com.enderio.enderio.init.EIOBlocks;
import com.enderio.enderio.init.EIOItems;
import com.enderio.enderio.init.EIORecipeTypes;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiRenderable;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SoulBindingEmiCategory extends EmiRecipeCategory {

    public static final EmiRecipeCategory CATEGORY = new SoulBindingEmiCategory();

    private static final int WIDTH = 118;
    private static final int HEIGHT = 44;

    private SoulBindingEmiCategory() {
        super(EnderIO.id("soul_binding"), (EmiRenderable) (graphics, x, y, delta) -> {
        });
    }

    @Override
    public Component getName() {
        return EIOEmiLang.SOUL_BINDING_TITLE;
    }

    public static class Recipe extends EioEmiRecipe<RecipeHolder<SoulBindingRecipe>> {

        public Recipe(RecipeHolder<SoulBindingRecipe> recipe) {
            super(CATEGORY, recipe.id().identifier(), WIDTH, HEIGHT, recipe);
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            var recipeValue = data.value();

            // Soul vial input (varies by entity type / category / soul data)
            List<ItemStack> vials = new ArrayList<>();
            if (recipeValue.entityType().isPresent()) {
                vials.add(SoulVialItem.forSoul(Soul.of(recipeValue.entityType().get())));
            } else if (recipeValue.mobCategory().isPresent()) {
                var category = recipeValue.mobCategory().get();
                for (var entityType : BuiltInRegistries.ENTITY_TYPE) {
                    if (entityType.getCategory().equals(category)) {
                        vials.add(SoulVialItem.forSoul(Soul.of(entityType)));
                    }
                }
            } else if (recipeValue.soulData().isPresent()) {
                var soulData = recipeValue.soulData().get();
                // Try to resolve the soul from the data string
                var typeHolder = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(soulData));
                vials.add(SoulVialItem.forSoul(Soul.of(typeHolder)));
            }

            int x = 1;
            for (var vial : vials) {
                widgets.addSlot(EmiStack.of(vial), x, 11);
                x += 18;
            }

            // Input ingredient
            widgets.addSlot(EmiIngredient.of(recipeValue.input()), 50, 11);

            // Output: show one bound soul vial if possible
            widgets.addSlot(EmiStack.of(new ItemStack(EIOItems.SOUL_VIAL.get())), 91, 11).recipeContext(this);
        }
    }

    public static void registerRecipes(EmiRegistry registry, net.minecraft.world.item.crafting.RecipeMap map) {
        for (var holder : map.byType(EIORecipeTypes.SOUL_BINDING.get())) {
            registry.addRecipe(new Recipe(holder));
        }
    }

    @SuppressWarnings("unused")
    private static void unused(SoulBinderScreen s, SoulBoundUtils u, SoulData d, List<ItemStack> l) {}
}
