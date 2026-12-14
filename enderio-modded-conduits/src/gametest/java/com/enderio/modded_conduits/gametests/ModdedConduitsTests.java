package com.enderio.modded_conduits.gametests;

import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.testframework.conf.FrameworkConfiguration;
import net.neoforged.testframework.summary.DefaultLogSummaryDumper;
import net.neoforged.testframework.summary.JUnitSummaryDumper;

import java.nio.file.Path;

/** Registers the test-only mod's annotated tests and structure templates. */
@Mod(ModdedConduitsTests.MOD_ID)
public class ModdedConduitsTests {
    public static final String MOD_ID = "enderio_modded_conduits_tests";

    public ModdedConduitsTests(IEventBus eventBus, ModContainer container) {
        var framework = FrameworkConfiguration.builder(Identifier.fromNamespaceAndPath(MOD_ID, "tests"))
            .setDumpers(new DefaultLogSummaryDumper(), new JUnitSummaryDumper(Path.of("../../BUILD-LOGS/chemical-junit")))
            .build().create();
        framework.init(eventBus, container);
    }
}
