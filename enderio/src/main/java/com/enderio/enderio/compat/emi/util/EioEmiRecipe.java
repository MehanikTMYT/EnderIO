package com.enderio.enderio.compat.emi.util;

import com.enderio.core.common.util.TooltipUtil;
import com.enderio.enderio.foundation.MachineRecipe;
import com.enderio.enderio.foundation.lang.EIOCommonLang;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jspecify.annotations.Nullable;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

/**
 * Base class for Ender IO machine recipe views in EMI.
 * Replaces the JEI {@code MachineRecipeCategory} base.
 */
public abstract class EioEmiRecipe<D> extends BasicEmiRecipe {

    public final D data;

    protected EioEmiRecipe(EmiRecipeCategory category, Identifier id, int width, int height, D data) {
        super(category, id, width, height);
        this.data = data;
    }

    protected static void background(WidgetHolder widgets, Identifier texture, int width, int height) {
        widgets.addTexture(texture, 0, 0, width, height, 0, 0, width, height, width, height);
    }

    protected static void addEnergyText(WidgetHolder widgets, RecipeHolder<? extends MachineRecipe<?>> recipe, int x, int y) {
        var text = energyString(recipe);
        var font = Minecraft.getInstance().font;
        widgets.addText(text, x, y, 0xff808080, false);
        widgets.addTooltipText(List.of(EIOCommonLang.TOOLTIP_ENERGY_EQUIVALENCE), x, y, font.width(text), font.lineHeight);
    }

    protected static Component energyString(RecipeHolder<? extends MachineRecipe<?>> recipe) {
        return TooltipUtil.withArgs(EIOCommonLang.ENERGY_AMOUNT,
                NumberFormat.getIntegerInstance(Locale.ENGLISH).format(recipe.value().getBaseEnergyCost()));
    }

    /** Replaces the JEI {@code MachineRecipeCategory#playerHasEnoughLevels} check. */
    protected static boolean playerHasEnoughLevels(@Nullable LocalPlayer player, int cost) {
        if (player == null) {
            return true;
        }
        if (player.isCreative()) {
            return true;
        }
        return cost < 40 && cost <= player.experienceLevel;
    }

    protected static void addSlot(WidgetHolder widgets, EmiIngredient stack, int x, int y, @Nullable Component tooltip) {
        var slot = widgets.addSlot(stack, x, y);
        if (tooltip != null) {
            slot.appendTooltip(tooltip);
        }
    }

    protected static List<EmiStack> outputStacks(RecipeHolder<? extends MachineRecipe<?>> recipe) {
        return RecipeUtil.getResultStacks(recipe).stream().map(s -> EmiStack.of(s.getItem())).toList();
    }
}
