package com.enderio.modded_conduits.common.modules.mekanism.chemical_filter;

import com.enderio.enderio.content.filters.FilterSlot;
import com.enderio.modded_conduits.common.modules.mekanism.MekanismModule;
import mekanism.api.chemical.ChemicalStack;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.access.ItemAccess;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class ChemicalFilterSlot extends FilterSlot<ChemicalStack> {

    public ChemicalFilterSlot(Supplier<ChemicalStack> getter, Consumer<ChemicalStack> setter, int slot, int x, int y) {
        super(getter, setter, slot, x, y);
    }

    @Override
    protected ChemicalStack emptyResource() {
        return ChemicalStack.EMPTY;
    }

    @Override
    public Optional<ChemicalStack> getResourceFrom(ItemStack itemStack) {
        if (itemStack.isEmpty()) {
            return Optional.empty();
        }

        var handler = itemStack.getCapability(MekanismModule.Capabilities.CHEMICAL_ITEM,
                ItemAccess.forStack(itemStack));
        if (handler != null && handler.size() > 0 && handler.getAmountAsInt(0) > 0) {
            return Optional.of(handler.getResource(0).toStack(handler.getAmountAsInt(0)));
        }

        return Optional.empty();
    }
}
