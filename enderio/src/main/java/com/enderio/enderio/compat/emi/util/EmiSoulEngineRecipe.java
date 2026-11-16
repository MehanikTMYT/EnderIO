/*
 * Ender IO
 * Copyright (c) 2013-2026, Team Ender IO (loui1545, Exallon, and contributors)
 * https://github.com/Team-EnderIO/EnderIO
 *
 * This file is part of Ender IO and is distributed under the Unlicense.
 * See https://github.com/Team-EnderIO/EnderIO/blob/dev/1.21.1/LICENSE.txt
 *
 * Fleet EMI-only port (26.1.2): base class for Soul Engine recipes (not a MachineRecipe).
 * See .port-tools/qa-out/enderio-emi-adapt-2026-11-15/REPORT.md for the JEI→EMI mapping.
 */
package com.enderio.enderio.compat.emi.util;

import com.enderio.enderio.api.soul.Soul;
import com.enderio.enderio.content.machines.soul_engine.SoulEngineBlockEntity;
import com.enderio.enderio.content.tools.vials.SoulVialItem;
import com.enderio.enderio.foundation.souldata.EngineSoul;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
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

public abstract class EmiSoulEngineRecipe extends BasicEmiRecipe {

    protected final EngineSoul.SoulData data;

    protected EmiSoulEngineRecipe(EmiRecipeCategory category, Identifier id, int width, int height,
            EngineSoul.SoulData data) {
        super(category, id, width, height);
        this.data = data;
    }

    /** Resolve the SoulData into input stacks (fluid + spawn egg + soul vial). */
    protected void addSoulEngineWidgets(WidgetHolder widgets) {
        List<FluidStack> fluids = new ArrayList<>();
        String fluid = data.fluid();
        if (fluid.startsWith("#")) { // fluid tag
            TagKey<Fluid> tag = TagKey.create(Registries.FLUID, Identifier.parse(fluid.substring(1)));
            BuiltInRegistries.FLUID.get(tag).ifPresent(s -> s.forEach(f ->
                fluids.add(new FluidStack(f, SoulEngineBlockEntity.FLUID_CAPACITY))));
        } else {
            Optional<Holder.Reference<Fluid>> delegate = BuiltInRegistries.FLUID
                .get(ResourceKey.create(Registries.FLUID, Identifier.parse(fluid)));
            delegate.ifPresent(ref -> fluids.add(new FluidStack(ref.value(), SoulEngineBlockEntity.FLUID_CAPACITY)));
        }

        // Fluid input tank
        if (!fluids.isEmpty()) {
            widgets.addTank(EmiIngredient.of(
                fluids.stream().map(fs -> EmiStack.of(fs.getFluid(), fs.getAmount())).toList()), 31, 3, 16, 16,
                    SoulEngineBlockEntity.FLUID_CAPACITY);
        }

        EntityType<?> value = BuiltInRegistries.ENTITY_TYPE.getValue(data.entitytype());
        if (data.getKey().equals(BuiltInRegistries.ENTITY_TYPE.getKey(value))) {
            SpawnEggItem.byId(value).ifPresent(spawnEggHolder ->
                widgets.addSlot(EmiStack.of(new ItemStack(spawnEggHolder)), 31, 21));
            ItemStack stack = SoulVialItem.forSoul(Soul.of(value));
            widgets.addSlot(EmiStack.of(stack), 49, 21);
        }
    }

    @SuppressWarnings("unused")
    private static void unused(Holder<?> h, Registries reg, Component c, ResourceKey<?> rk, TagKey<?> tk,
            CommonColors cc, EntityType<?> et, ItemStack is, SpawnEggItem sei, Fluid f, FluidStack fs) {}
}
