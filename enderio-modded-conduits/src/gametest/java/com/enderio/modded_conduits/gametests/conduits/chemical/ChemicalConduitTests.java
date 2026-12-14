package com.enderio.modded_conduits.gametests.conduits.chemical;

import com.enderio.enderio.EnderIO;
import com.enderio.enderio.api.io.RedstoneControl;
import com.enderio.modded_conduits.gametests.conduits.ConduitGameTestHelper;
import com.enderio.modded_conduits.common.modules.mekanism.MekanismModule;
import com.enderio.modded_conduits.common.modules.mekanism.chemical.ChemicalConduitConnectionConfig;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.neoforged.testframework.DynamicTest;
import net.neoforged.testframework.annotation.ForEachTest;
import net.neoforged.testframework.annotation.RegisterStructureTemplate;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.GameTest;
import net.neoforged.testframework.gametest.StructureTemplateBuilder;

import java.util.function.Supplier;

@ForEachTest(groups = "conduit.chemical")
public class ChemicalConduitTests {

    private static final String TWO_TANKS = EnderIO.MOD_ID + ":chemical_conduit_two_tanks";

    // @formatter:off
    @RegisterStructureTemplate(TWO_TANKS)
    public static final Supplier<StructureTemplate> TWO_TANKS_TEMPLATE = StructureTemplateBuilder.lazy(3, 1, 1,
        builder -> builder
            .set(0, 0, 0, Blocks.BARREL.defaultBlockState()) 
            .set(2, 0, 0, Blocks.BARREL.defaultBlockState())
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
}
