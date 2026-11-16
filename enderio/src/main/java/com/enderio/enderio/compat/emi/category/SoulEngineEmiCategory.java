/*
 * Ender IO
 * Copyright (c) 2013-2026, Team Ender IO (loui1545, Exallon, and contributors)
 * https://github.com/Team-EnderIO/EnderIO
 *
 * This file is part of Ender IO and is distributed under the Unlicense.
 * See https://github.com/Team-EnderIO/EnderIO/blob/dev/1.21.1/LICENSE.txt
 *
 * Fleet EMI-only port (26.1.2): replaces JEI SoulEngineCategory.
 * See .port-tools/qa-out/enderio-emi-adapt-2026-11-15/REPORT.md for the JEI→EMI mapping.
 */
package com.enderio.enderio.compat.emi.category;

import com.enderio.enderio.EnderIO;
import com.enderio.enderio.api.soul.Soul;
import com.enderio.enderio.client.content.machines.gui.screen.SoulEngineScreen;
import com.enderio.enderio.compat.emi.EIOEmiLang;
import com.enderio.enderio.compat.emi.util.EmiSoulEngineRecipe;
import com.enderio.enderio.content.machines.soul_engine.SoulEngineBlockEntity;
import com.enderio.enderio.content.tools.vials.SoulVialItem;
import com.enderio.enderio.foundation.souldata.EngineSoul;
import com.enderio.enderio.init.EIOBlocks;
import com.enderio.enderio.init.EIOItems;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiRenderable;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.CommonColors;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SoulEngineEmiCategory extends EmiRecipeCategory {

    public static final EmiRecipeCategory CATEGORY = new SoulEngineEmiCategory();

    private static final int WIDTH = 124;
    private static final int HEIGHT = 53;

    private SoulEngineEmiCategory() {
        super(EnderIO.id("soul_engine"), (EmiRenderable) (graphics, x, y, delta) -> {
        });
    }

    @Override
    public Component getName() {
        return EIOEmiLang.SOUL_ENGINE_TITLE;
    }

    public static class Recipe extends EmiSoulEngineRecipe {

        public Recipe(EngineSoul.SoulData data) {
            super(CATEGORY, data.getKey(), WIDTH, HEIGHT, data);
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            addSoulEngineWidgets(widgets);
        }
    }

    public static void registerRecipes(EmiRegistry registry) {
        for (var data : EngineSoul.RELOAD_LISTENER.map.values()) {
            registry.addRecipe(new Recipe(data));
        }
    }

    @SuppressWarnings("unused")
    private static void unused(SoulEngineScreen s, Soul u, CommonColors c, TagKey<?> t, ResourceKey<?> r, FluidStack f, GuiGraphicsExtractor g) {}
}
