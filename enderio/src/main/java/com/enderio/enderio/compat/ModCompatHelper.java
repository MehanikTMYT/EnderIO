package com.enderio.enderio.compat;

import net.neoforged.fml.ModList;

public class ModCompatHelper {

    private static boolean initialized = false;
    private static boolean hasEMI;
    private static boolean hasIris;

    public static boolean hasRecipeViewer() {
        init();
        // Fleet EMI-only policy (26.1.2): JEI removed; the recipe viewer is now EMI.
        return hasEMI;
    }

    public static boolean hasIris() {
        init();
        return hasIris;
    }

    private static void init() {
        if (!initialized) {
            hasEMI = ModList.get().isLoaded("emi");
            hasIris = ModList.get().isLoaded("iris");
            initialized = true;
        }
    }
}
