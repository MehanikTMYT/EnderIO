package com.enderio.modded_conduits.gametests.conduits.chemical;

import com.enderio.enderio.EnderIO;
import com.enderio.enderio.api.io.RedstoneControl;
import com.enderio.modded_conduits.common.modules.mekanism.MekanismModule;
import com.enderio.modded_conduits.common.modules.mekanism.chemical.ChemicalConduit;
import com.enderio.modded_conduits.common.modules.mekanism.chemical.ChemicalConduitConnectionConfig;
import com.enderio.modded_conduits.common.modules.mekanism.chemical_filter.EnderChemicalFilter;
import com.enderio.modded_conduits.gametests.conduits.ConduitGameTestHelper;
import mekanism.api.RelativeSide;
import mekanism.api.chemical.ChemicalResource;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.registries.MekanismChemicals;
import mekanism.common.tile.TileEntityChemicalTank;
import mekanism.common.tile.component.config.DataType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.testframework.DynamicTest;
import net.neoforged.testframework.annotation.ForEachTest;
import net.neoforged.testframework.annotation.RegisterStructureTemplate;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.GameTest;
import net.neoforged.testframework.gametest.StructureTemplateBuilder;

import java.util.List;
import java.util.function.Supplier;

@ForEachTest(groups = "conduit.chemical")
public class ChemicalConduitTests {

    private static final String TWO_TANKS = EnderIO.MOD_ID + ":chemical_conduit_two_tanks";

    // @formatter:off
    @RegisterStructureTemplate(TWO_TANKS)
    public static final Supplier<StructureTemplate> TWO_TANKS_TEMPLATE = StructureTemplateBuilder.lazy(3, 1, 1,
        builder -> builder
            .set(0, 0, 0, MekanismBlocks.BASIC_CHEMICAL_TANK.get().defaultBlockState())
            .set(2, 0, 0, MekanismBlocks.BASIC_CHEMICAL_TANK.get().defaultBlockState())
    );
    // @formatter:on

    @GameTest
    @TestHolder(description = "Tests basic chemical conduit functionality.")
    public static void chemicalConduitBasicTransfer(final DynamicTest test) {
        test.registerGameTestTemplate(() -> StructureTemplateBuilder
            .withSize(1, 1, 3)
            .set(0, 0, 0, Blocks.BARREL.defaultBlockState())
            .set(0, 0, 2, Blocks.BARREL.defaultBlockState()));

        test.onGameTest(ConduitGameTestHelper.class, helper -> {
            var chemicalConduit = helper.getConduit(MekanismModule.CHEMICAL);
            final int tickRate = 5; 

            helper.startSequence()
                .thenExecute(() -> helper.setBlock(0, 0, 1, Blocks.AIR))
                .thenExecute(() -> helper.placeConduit(chemicalConduit, 0, 0, 1))
                .thenExecute(() -> helper
                    .getConduitBundle(0, 0, 1, false)
                    .setConnectionConfig(chemicalConduit, Direction.NORTH,
                        ChemicalConduitConnectionConfig.DEFAULT.withIsExtract(true).withIsInsert(false).withExtractRedstoneControl(RedstoneControl.NEVER_ACTIVE)))
                .thenExecute(() -> helper
                    .getConduitBundle(0, 0, 1, false)
                    .setConnectionConfig(chemicalConduit, Direction.SOUTH, ChemicalConduitConnectionConfig.DEFAULT.withIsExtract(false).withIsInsert(true)))
                .thenSucceed();
        });
    }

    // These fixtures use real Mekanism tanks. Only initial contents are seeded directly;
    // all conduit movement is performed by the production network ticker.
    private static ChemicalResource hydrogen() {
        return ChemicalResource.of(MekanismChemicals.HYDROGEN);
    }

    private static ChemicalResource oxygen() {
        return ChemicalResource.of(MekanismChemicals.OXYGEN);
    }

    private static TileEntityChemicalTank tank(ConduitGameTestHelper helper, int x) {
        var entity = helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(x, 0, 0)));
        if (!(entity instanceof TileEntityChemicalTank chemicalTank)) {
            throw helper.assertionException("Expected real chemical tank at x=" + x);
        }
        return chemicalTank;
    }

    private static ResourceHandler<ChemicalResource> handler(ConduitGameTestHelper helper, int x) {
        var handler = helper.getLevel().getCapability(MekanismModule.Capabilities.CHEMICAL,
            helper.absolutePos(new BlockPos(x, 0, 0)), x == 0 ? Direction.EAST : Direction.WEST);
        if (handler == null) {
            throw helper.assertionException("Missing sided chemical capability at x=" + x);
        }
        return handler;
    }

    private static void prepare(ConduitGameTestHelper helper) {
        for (int x : new int[] {0, 2}) {
            var config = tank(helper, x).configComponent.getConfig(TransmissionType.CHEMICAL);
            config.setEjecting(false);
            for (var side : RelativeSide.values()) {
                config.setDataType(DataType.INPUT_OUTPUT, side);
            }
        }
        helper.setBlock(1, 0, 0, Blocks.AIR);
        helper.placeConduit(helper.getConduit(MekanismModule.CHEMICAL), 1, 0, 0);
        sourceEnabled(helper, false);
        helper.getConduitBundle(1, 0, 0, false).setConnectionConfig(helper.getConduit(MekanismModule.CHEMICAL),
            Direction.EAST, ChemicalConduitConnectionConfig.DEFAULT.withIsExtract(false).withIsInsert(true));
    }

    private static void sourceEnabled(ConduitGameTestHelper helper, boolean enabled) {
        helper.getConduitBundle(1, 0, 0, false).setConnectionConfig(helper.getConduit(MekanismModule.CHEMICAL),
            Direction.WEST, ChemicalConduitConnectionConfig.DEFAULT.withIsExtract(true).withIsInsert(false)
                .withExtractRedstoneControl(enabled ? RedstoneControl.ALWAYS_ACTIVE : RedstoneControl.NEVER_ACTIVE));
    }

    private static void seed(ConduitGameTestHelper helper, int x, int amount) {
        try (var transaction = Transaction.openRoot()) {
            tank(helper, x).getChemicalTank().setContents(hydrogen(), amount, transaction);
            transaction.commit();
        }
        assertAmount(helper, x, amount);
    }

    private static void check(ConduitGameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            throw helper.assertionException(message);
        }
    }

    private static void assertAmount(ConduitGameTestHelper helper, int x, long expected) {
        var contents = tank(helper, x).getChemicalTank();
        check(helper, contents.amountAsLong() == expected,
            "Tank x=" + x + ": expected " + expected + ", got " + contents.amountAsLong());
        check(helper, expected == 0 ? contents.isEmpty() : contents.resource().equals(hydrogen()),
            "Unexpected chemical at x=" + x);
        var sided = handler(helper, x);
        check(helper, sided.getAmountAsLong(0) == expected, "Sided capability disagrees with tank contents");
    }

    private static void assertConserved(ConduitGameTestHelper helper, long source, long destination) {
        assertAmount(helper, 0, source);
        assertAmount(helper, 2, destination);
        check(helper, tank(helper, 0).getChemicalTank().amountAsLong()
            + tank(helper, 2).getChemicalTank().amountAsLong() == source + destination, "Chemical conservation failed");
    }

    private static void filter(ConduitGameTestHelper helper, Direction side, int slot,
        ChemicalResource match, boolean deny) {
        var item = MekanismModule.BASIC_CHEMICAL_FILTER.toStack();
        item.set(MekanismModule.CHEMICAL_FILTER, new EnderChemicalFilter(List.of(match.toStack(1)), deny));
        var conduit = helper.getConduit(MekanismModule.CHEMICAL);
        check(helper, conduit.value().isItemValid(slot, item), "Chemical filter rejected by conduit slot");
        helper.getConduitBundle(1, 0, 0, false).getConnectionInventory(conduit, side).setStackInSlot(slot, item);
    }

    @GameTest(template = TWO_TANKS)
    @TestHolder(description = "Inserts a chemical conduit into a bundle and connects real chemical capabilities.")
    public static void chemicalBundleInsertion(ConduitGameTestHelper helper) {
        prepare(helper);
        helper.startSequence().thenExecuteAfter(10, () -> {
            var conduit = helper.getConduit(MekanismModule.CHEMICAL);
            var bundle = helper.getConduitBundle(1, 0, 0, false);
            check(helper, bundle.hasConduitStrict(conduit), "Placed conduit absent from bundle");
            check(helper, bundle.getConnectedConduits(Direction.WEST).contains(conduit), "Source not connected");
            check(helper, bundle.getConnectedConduits(Direction.EAST).contains(conduit), "Destination not connected");
            check(helper, bundle.getConduitNode(conduit).getNetwork() != null, "Missing chemical network");
            assertConserved(helper, 0, 0);
        }).thenSucceed();
    }

    @GameTest(template = TWO_TANKS)
    @TestHolder(description = "Extracts from a real basic tank, checking rollback and committed remainder.")
    public static void chemicalTankExtraction(ConduitGameTestHelper helper) {
        prepare(helper);
        seed(helper, 0, 1000);
        try (var transaction = Transaction.openRoot()) {
            check(helper, handler(helper, 0).extract(hydrogen(), 400, transaction) == 400, "Simulated extraction failed");
        }
        assertAmount(helper, 0, 1000);
        try (var transaction = Transaction.openRoot()) {
            check(helper, handler(helper, 0).extract(hydrogen(), 400, transaction) == 400, "Committed extraction failed");
            transaction.commit();
        }
        assertConserved(helper, 600, 0);
        helper.succeed();
    }

    @GameTest(template = TWO_TANKS)
    @TestHolder(description = "Inserts into a real basic tank, checking rollback and incompatible chemical rejection.")
    public static void chemicalTankInsertion(ConduitGameTestHelper helper) {
        prepare(helper);
        try (var transaction = Transaction.openRoot()) {
            check(helper, handler(helper, 2).insert(hydrogen(), 700, transaction) == 700, "Simulated insertion failed");
        }
        assertAmount(helper, 2, 0);
        try (var transaction = Transaction.openRoot()) {
            check(helper, handler(helper, 2).insert(hydrogen(), 700, transaction) == 700, "Committed insertion failed");
            transaction.commit();
        }
        try (var transaction = Transaction.openRoot()) {
            check(helper, handler(helper, 2).insert(oxygen(), 100, transaction) == 0, "Mixed chemicals accepted");
            transaction.commit();
        }
        assertConserved(helper, 0, 700);
        helper.succeed();
    }

    @GameTest(template = TWO_TANKS)
    @TestHolder(description = "A matching basic extraction filter permits ticker movement without duplication.")
    public static void chemicalMatchingBasicFilter(ConduitGameTestHelper helper) {
        prepare(helper);
        filter(helper, Direction.WEST, ChemicalConduit.EXTRACT_FILTER_SLOT, hydrogen(), false);
        seed(helper, 0, 1000);
        sourceEnabled(helper, true);
        helper.startSequence().thenExecuteAfter(40, () -> assertConserved(helper, 0, 1000)).thenSucceed();
    }

    @GameTest(template = TWO_TANKS)
    @TestHolder(description = "A mismatching basic insertion filter blocks transfer; replacing it permits transfer.")
    public static void chemicalMismatchingBasicFilter(ConduitGameTestHelper helper) {
        prepare(helper);
        filter(helper, Direction.EAST, ChemicalConduit.INSERT_FILTER_SLOT, oxygen(), false);
        seed(helper, 0, 1000);
        sourceEnabled(helper, true);
        helper.startSequence()
            .thenExecuteAfter(30, () -> assertConserved(helper, 1000, 0))
            .thenExecute(() -> filter(helper, Direction.EAST, ChemicalConduit.INSERT_FILTER_SLOT, hydrogen(), false))
            .thenExecuteAfter(40, () -> assertConserved(helper, 0, 1000)).thenSucceed();
    }

    @GameTest(template = TWO_TANKS)
    @TestHolder(description = "The real chemical ticker obeys redstone control and transfers between basic tanks.")
    public static void chemicalTickerTransfer(ConduitGameTestHelper helper) {
        prepare(helper);
        seed(helper, 0, 1000);
        helper.startSequence()
            .thenExecuteAfter(20, () -> assertConserved(helper, 1000, 0))
            .thenExecute(() -> sourceEnabled(helper, true))
            .thenExecuteAfter(40, () -> assertConserved(helper, 0, 1000)).thenSucceed();
    }

    @GameTest(template = TWO_TANKS)
    @TestHolder(description = "A nearly full destination accepts only available capacity and preserves the source remainder.")
    public static void chemicalPartialCapacityTransfer(ConduitGameTestHelper helper) {
        prepare(helper);
        int capacity = tank(helper, 2).getChemicalTank().capacityAsInt(hydrogen());
        check(helper, capacity > 1000, "Unexpected basic tank capacity");
        seed(helper, 0, 1000);
        seed(helper, 2, capacity - 137);
        sourceEnabled(helper, true);
        helper.startSequence()
            .thenExecuteAfter(40, () -> assertConserved(helper, 863, capacity))
            .thenExecuteAfter(20, () -> assertConserved(helper, 863, capacity)).thenSucceed();
    }

    @GameTest(template = TWO_TANKS, timeoutTicks = 160)
    @TestHolder(description = "Disconnecting the source stops a proven working transfer; reconnecting resumes it.")
    public static void chemicalDisconnectStopsTransfer(ConduitGameTestHelper helper) {
        prepare(helper);
        seed(helper, 0, 1000);
        sourceEnabled(helper, true);
        helper.startSequence()
            .thenExecuteAfter(40, () -> assertConserved(helper, 0, 1000))
            .thenExecute(() -> {
                var bundle = helper.getConduitBundle(1, 0, 0, false);
                var conduit = helper.getConduit(MekanismModule.CHEMICAL);
                bundle.setConnectionConfig(conduit, Direction.WEST,
                    bundle.getConnectionConfig(conduit, Direction.WEST).disconnected());
                seed(helper, 0, 1000);
            })
            .thenExecuteAfter(30, () -> assertConserved(helper, 1000, 1000))
            .thenExecute(() -> sourceEnabled(helper, true))
            .thenExecuteAfter(40, () -> assertConserved(helper, 0, 2000)).thenSucceed();
    }

    @GameTest(template = TWO_TANKS)
    @TestHolder(description = "EnderChemicalFilter deny-list blocks a listed chemical and permits an unlisted chemical.")
    public static void chemicalEnderDenyFilter(ConduitGameTestHelper helper) {
        prepare(helper);
        filter(helper, Direction.WEST, ChemicalConduit.EXTRACT_FILTER_SLOT, hydrogen(), true);
        seed(helper, 0, 1000);
        sourceEnabled(helper, true);
        helper.startSequence()
            .thenExecuteAfter(30, () -> assertConserved(helper, 1000, 0))
            .thenExecute(() -> filter(helper, Direction.WEST, ChemicalConduit.EXTRACT_FILTER_SLOT, oxygen(), true))
            .thenExecuteAfter(40, () -> assertConserved(helper, 0, 1000)).thenSucceed();
    }
}
