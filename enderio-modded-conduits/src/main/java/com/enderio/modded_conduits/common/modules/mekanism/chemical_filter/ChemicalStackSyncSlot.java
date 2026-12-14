package com.enderio.modded_conduits.common.modules.mekanism.chemical_filter;

import com.enderio.core.common.network.menu.SyncSlot;
import com.enderio.core.common.network.menu.payload.IdentifierSlotPayload;
import com.enderio.core.common.network.menu.payload.LongSlotPayload;
import com.enderio.core.common.network.menu.payload.PairSlotPayload;
import com.enderio.core.common.network.menu.payload.SlotPayload;
import mekanism.api.MekanismAPI;
import mekanism.api.chemical.ChemicalStack;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

public abstract class ChemicalStackSyncSlot implements SyncSlot {

    public static ChemicalStackSyncSlot standalone() {
        return new ChemicalStackSyncSlot() {
            private ChemicalStack value = ChemicalStack.EMPTY;

            @Override
            public ChemicalStack get() {
                return value;
            }

            @Override
            public void set(ChemicalStack value) {
                this.value = value;
            }
        };
    }

    public static ChemicalStackSyncSlot simple(Supplier<ChemicalStack> getter, Consumer<ChemicalStack> setter) {
        return new ChemicalStackSyncSlot() {

            @Override
            public ChemicalStack get() {
                return getter.get();
            }

            @Override
            public void set(ChemicalStack value) {
                setter.accept(value);
            }
        };
    }

    public static ChemicalStackSyncSlot readOnly(Supplier<ChemicalStack> getter) {
        return new ChemicalStackSyncSlot() {

            @Override
            public ChemicalStack get() {
                return getter.get();
            }

            @Override
            public void set(ChemicalStack value) {
                throw new UnsupportedOperationException("Attempt to set a read-only sync slot.");
            }
        };
    }

    private ChemicalStack lastValue = ChemicalStack.EMPTY;

    public abstract ChemicalStack get();

    public abstract void set(ChemicalStack value);

    @Override
    public ChangeType detectChanges() {
        var currentValue = get();
        if (Objects.equals(currentValue, lastValue)) {
            return ChangeType.NONE;
        }

        var changeType = currentValue.typeHolder().equals(lastValue.typeHolder()) ? ChangeType.PARTIAL
                : ChangeType.FULL;
        lastValue = currentValue.copy();
        return changeType;
    }

    @Override
    public SlotPayload createPayload(Level level, ChangeType changeType) {
        if (changeType == ChangeType.PARTIAL) {
            return new LongSlotPayload(get().amount());
        }

        return new PairSlotPayload(new IdentifierSlotPayload(chemicalId(get())), new LongSlotPayload(get().amount()));
    }

    @Override
    public void unpackPayload(Level level, SlotPayload payload) {
        if (payload instanceof LongSlotPayload(long amount)) {
            set(get().copyWithAmount(saturate(amount)));
        } else if (payload instanceof PairSlotPayload(SlotPayload left, SlotPayload right)) {
            if (left instanceof IdentifierSlotPayload(Identifier chemicalId)
                    && right instanceof LongSlotPayload(long amount)) {
                var chemical = MekanismAPI.CHEMICAL_REGISTRY.get(chemicalId);
                if (chemical.isPresent() && amount > 0) {
                    set(new ChemicalStack(chemical.get(), saturate(amount)));
                } else {
                    set(ChemicalStack.EMPTY);
                }
            }
        }
    }

    private static Identifier chemicalId(ChemicalStack stack) {
        if (stack.isEmpty()) {
            return MekanismAPI.EMPTY_CHEMICAL_KEY.identifier();
        }

        return stack.typeHolder().unwrapKey().map(ResourceKey::identifier)
                .orElse(MekanismAPI.EMPTY_CHEMICAL_KEY.identifier());
    }

    private static int saturate(long amount) {
        return (int) Math.min(Math.max(amount, 0L), Integer.MAX_VALUE);
    }
}
