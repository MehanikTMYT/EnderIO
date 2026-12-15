package com.enderio.enderio.foundation.souldata;

import com.enderio.enderio.api.soul.Soul;
import com.enderio.enderio.api.soul.binding.SoulBindable;
import com.enderio.enderio.content.machines.farming_station.FarmingStationBlockEntity;
import com.enderio.enderio.content.machines.solar_panel.SolarPanelBlockEntity;
import com.enderio.enderio.content.machines.solar_panel.SolarPanelTier;
import com.enderio.enderio.content.machines.soul_engine.SoulEngineBlockEntity;
import com.enderio.enderio.gametests.util.EnderGameTestHelper;
import com.enderio.enderio.init.EIOBlocks;
import net.minecraft.resources.Identifier;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.testframework.DynamicTest;
import net.neoforged.testframework.annotation.ForEachTest;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.GameTest;
import net.neoforged.testframework.gametest.StructureTemplateBuilder;

import java.util.HashMap;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

@ForEachTest(groups = "machines.soul_cache")
public class SoulCacheLifecycleTests {
    private static final Soul PHANTOM = Soul.of(EntityType.PHANTOM);
    private static final Identifier ID = Identifier.withDefaultNamespace("phantom");

    @GameTest
    @TestHolder(description = "Farming Station clears and restores soul data on reload without rebinding.")
    public static void farmSoulCache(final DynamicTest test) {
        register(test, () -> EIOBlocks.FARMING_STATION.get().defaultBlockState(), FarmingStationBlockEntity.class,
            FarmingStationBlockEntity::serverTick, FarmSoul.RELOAD_LISTENER,
            new FarmSoul.SoulData(ID, .5f, 1, 1), new FarmSoul.SoulData(ID, .75f, 2, 1));
    }

    @GameTest
    @TestHolder(description = "Solar Panel clears and restores soul data on reload without rebinding.")
    public static void solarSoulCache(final DynamicTest test) {
        register(test, () -> EIOBlocks.SOLAR_PANELS.get(SolarPanelTier.ENERGETIC).get().defaultBlockState(),
            SolarPanelBlockEntity.class, SolarPanelBlockEntity::serverTick, SolarSoul.RELOAD_LISTENER,
            new SolarSoul.SoulData(ID, true, true, Optional.empty()),
            new SolarSoul.SoulData(ID, false, false, Optional.empty()));
    }

    @GameTest
    @TestHolder(description = "Soul Engine clears and restores soul data on reload without rebinding.")
    public static void engineSoulCache(final DynamicTest test) {
        register(test, () -> EIOBlocks.SOUL_ENGINE.get().defaultBlockState(), SoulEngineBlockEntity.class,
            SoulEngineBlockEntity::serverTick, EngineSoul.RELOAD_LISTENER,
            new EngineSoul.SoulData(ID, "minecraft:water", 10, 4),
            new EngineSoul.SoulData(ID, "minecraft:water", 20, 6));
    }

    private static <M extends net.minecraft.world.level.block.entity.BlockEntity & SoulBindable, D extends SoulData>
            void register(DynamicTest test, Supplier<BlockState> block, Class<M> machineType, Consumer<M> tick,
                          SoulDataReloadListener<D> listener, D original, D replacement) {
        test.registerGameTestTemplate(() -> StructureTemplateBuilder.withSize(1, 1, 1).set(0, 0, 0, block.get()));
        test.onGameTest(EnderGameTestHelper.class, helper -> helper.startSequence()
            .thenExecute(() -> {
                M machine = helper.getBlockEntity(0, 0, 0, machineType);
                // The dedicated test server owns this map. All swaps, direct machine ticks
                // and restoration happen in one server-thread step, even on failure.
                var previous = new HashMap<>(listener.map);
                var without = new HashMap<>(previous);
                without.remove(ID);
                var initial = new HashMap<>(without);
                initial.put(ID, original);
                var changed = new HashMap<>(without);
                changed.put(ID, replacement);
                var resources = helper.getLevel().getServer().getResourceManager();
                try {
                    listener.apply(initial, resources, InactiveProfiler.INSTANCE);
                    machine.bindSoul(PHANTOM);
                    tick.accept(machine);
                    assertCache(helper, machine, original, "initial mapping");

                    listener.apply(without, resources, InactiveProfiler.INSTANCE);
                    tick.accept(machine);
                    assertCache(helper, machine, null, "removed mapping");
                    helper.assertTrue(machine.getBoundSoul().equals(PHANTOM), "Reload must not remove the bound soul");

                    listener.apply(without, resources, InactiveProfiler.INSTANCE);
                    listener.apply(changed, resources, InactiveProfiler.INSTANCE);
                    tick.accept(machine);
                    assertCache(helper, machine, replacement, "restored after two applies, without rebinding");

                    listener.apply(initial, resources, InactiveProfiler.INSTANCE);
                    tick.accept(machine);
                    assertCache(helper, machine, original, "updated mapping");

                    machine.bindSoul(Soul.EMPTY);
                    listener.apply(changed, resources, InactiveProfiler.INSTANCE);
                    tick.accept(machine);
                    assertCache(helper, machine, null, "empty soul after reload");
                    machine.bindSoul(PHANTOM);
                    assertCache(helper, machine, replacement, "rebind uses latest mapping before tick");
                } finally {
                    listener.apply(previous, resources, InactiveProfiler.INSTANCE);
                }
            }).thenSucceed());
    }

    private static void assertCache(EnderGameTestHelper helper, Object machine, Object expected, String phase) {
        try {
            // Inspect the derived data only in the test. No production accessor or test hook.
            var field = machine.getClass().getDeclaredField("soulData");
            field.setAccessible(true);
            helper.assertTrue(field.get(machine) == expected, "Unexpected soul cache: " + phase);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot inspect the machine soul cache", e);
        }
    }
}
