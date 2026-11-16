/*
 * Ender IO
 * Copyright (c) 2013-2026, Team Ender IO (loui1545, Exallon, and contributors)
 * https://github.com/Team-EnderIO/EnderIO
 *
 * This file is part of Ender IO and is distributed under the Unlicense.
 * See https://github.com/Team-EnderIO/EnderIO/blob/dev/1.21.1/LICENSE.txt
 *
 * Fleet EMI-only port (26.1.2): replaces JEI EnchanterCategory.
 * See .port-tools/qa-out/enderio-emi-adapt-2026-11-15/REPORT.md for the JEI→EMI mapping.
 */
package com.enderio.enderio.compat.emi.category;

import com.enderio.enderio.EnderIO;
import com.enderio.enderio.compat.emi.EIOEmiLang;
import com.enderio.enderio.content.enchanter.EnchanterRecipe;
import com.enderio.enderio.init.EIOBlocks;
import com.enderio.enderio.init.EIORecipeTypes;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiRenderable;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.List;

public class EnchanterEmiCategory extends EmiRecipeCategory {

    public static final EmiRecipeCategory CATEGORY = new EnchanterEmiCategory();

    private static final int WIDTH = 146;
    private static final int HEIGHT = 40;

    private EnchanterEmiCategory() {
        super(EnderIO.id("enchanter"), (EmiRenderable) (graphics, x, y, delta) -> {
        });
    }

    @Override
    public Component getName() {
        return EIOEmiLang.ENCHANTER_TITLE;
    }

    public static class Recipe extends BasicEmiRecipe {
        private final RecipeHolder<EnchanterRecipe> holder;
        private final int level;

        public Recipe(RecipeHolder<EnchanterRecipe> holder, int level) {
            super(CATEGORY, holder.id().identifier(), WIDTH, HEIGHT);
            this.holder = holder;
            this.level = level;
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            var recipe = holder.value();
            var enchantment = recipe.enchantment();

            // Book input
            widgets.addSlot(EmiStack.of(new ItemStack(Items.WRITABLE_BOOK)), 1, 11);
            // Catalyst input
            widgets.addSlot(EmiIngredient.of(recipe.input().ingredient()), 50, 11);
            // Lapis input
            widgets.addSlot(EmiIngredient.of(ItemTags.LAPIS_ORES), 70, 11);
            // Output enchanted book
            widgets.addSlot(EmiStack.of(recipe.getBookForLevel(level).create()), 129, 11).recipeContext(this);

            // Enchantment name
            Component title = Enchantment.getFullname(enchantment, level);
            var mc = Minecraft.getInstance();
            widgets.addText(title, WIDTH - mc.font.width(title), 0, 0xff8b8b8b, false);

            // XP cost
            int cost = recipe.getXPCostForLevel(level);
            String costText = cost < 0 ? "err" : Integer.toString(cost);
            String text = I18n.get("container.repair.cost", costText);
            LocalPlayer player = mc.player;
            int mainColor = player != null && (player.isCreative() || cost < 40 && cost <= player.experienceLevel)
                ? 0xFF80FF20 : 0xFFFF6060;
            int repairTextWidth = mc.font.width(text);
            widgets.addText(Component.literal(text), WIDTH - 2 - repairTextWidth, HEIGHT - 8, mainColor, false);
        }
    }

    /** One EMI recipe per enchantment level (mirrors JEI WrappedEnchanterRecipe). */
    public static void registerRecipes(EmiRegistry registry, net.minecraft.world.item.crafting.RecipeMap map) {
        for (var holder : map.byType(EIORecipeTypes.ENCHANTING.get())) {
            var recipe = holder.value();
            for (int i = 1; i <= recipe.enchantment().value().getMaxLevel(); i++) {
                registry.addRecipe(new Recipe(holder, i));
            }
        }
    }

    @SuppressWarnings("unused")
    private static void unused(GuiGraphicsExtractor g, SlotWidget s, EmiIngredient i, EmiStack e) {}
}
