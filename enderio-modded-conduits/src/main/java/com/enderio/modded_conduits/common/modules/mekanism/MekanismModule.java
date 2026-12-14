package com.enderio.modded_conduits.common.modules.mekanism;

import com.enderio.core.common.registries.MenuDeferredRegister;
import com.enderio.enderio.EnderIO;
import com.enderio.enderio.api.EnderIOAPI;
import com.enderio.enderio.api.EnderIOCapabilities;
import com.enderio.enderio.api.EnderIORegistries;
import com.enderio.enderio.api.conduits.Conduit;
import com.enderio.enderio.api.conduits.ConduitApi;
import com.enderio.enderio.api.conduits.ConduitIngredient;
import com.enderio.enderio.api.conduits.ConduitType;
import com.enderio.enderio.api.conduits.connection.config.ConnectionConfigType;
import com.enderio.enderio.api.conduits.connection.path.PriorityConnectionPathComparator;
import com.enderio.enderio.content.filters.AbstractFilterItem;
import com.enderio.enderio.init.EIOItems;
import com.enderio.modded_conduits.common.modules.ConduitCommonModule;
import com.enderio.modded_conduits.common.modules.mekanism.chemical.ChemicalConduit;
import com.enderio.modded_conduits.common.modules.mekanism.chemical.ChemicalConduitConnectionConfig;
import com.enderio.modded_conduits.common.modules.mekanism.chemical.ChemicalTicker;
import com.enderio.modded_conduits.common.modules.mekanism.chemical_filter.ChemicalFilter;
import com.enderio.modded_conduits.common.modules.mekanism.chemical_filter.EnderChemicalFilter;
import com.enderio.modded_conduits.common.modules.mekanism.chemical_filter.EnderChemicalFilterItem;
import com.enderio.modded_conduits.common.modules.mekanism.chemical_filter.EnderChemicalFilterMenu;
import com.mojang.serialization.Codec;
import mekanism.api.chemical.ChemicalResource;
import net.minecraft.advancements.criterion.InventoryChangeTrigger;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.ItemCapability;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.function.BiConsumer;
import java.util.function.Supplier;

public class MekanismModule implements ConduitCommonModule {

    public static final MekanismModule INSTANCE = new MekanismModule();

    private static final ModLoadedCondition CONDITION = new ModLoadedCondition("mekanism");

    // region Registries

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EnderIO.MOD_ID);
    private static final MenuDeferredRegister MENUS = MenuDeferredRegister.create(EnderIO.MOD_ID);

    private static final DeferredRegister<ConduitType<?, ?>> CONDUIT_TYPES = DeferredRegister
            .create(EnderIORegistries.CONDUIT_TYPE, EnderIO.MOD_ID);

    private static final DeferredRegister<ConnectionConfigType<?>> CONDUIT_CONNECTION_CONFIG_TYPES = DeferredRegister
            .create(EnderIORegistries.CONDUIT_CONNECTION_CONFIG_TYPE, EnderIO.MOD_ID);

    private static final DeferredRegister<DataComponentType<?>> DATA_COMPONENT_TYPES = DeferredRegister
            .create(Registries.DATA_COMPONENT_TYPE, EnderIO.MOD_ID);

    // endregion

    public static final Supplier<ConduitType<ChemicalConduit, ChemicalConduitConnectionConfig>> TYPE_CHEMICAL = CONDUIT_TYPES
            .register("chemical", () -> ConduitType
                    .builder(ChemicalConduit.CODEC, ChemicalConduitConnectionConfig.TYPE)
                    .doesRequireNetworkCaches()
                    .ticker(ChemicalTicker.INSTANCE, 5)
                    .connectionComparerFromReference(new PriorityConnectionPathComparator(conn -> conn
                            .node().getConnectionConfig(conn.connectionSide(), ChemicalConduitConnectionConfig.TYPE)
                            .insertPriority()))
                    .build());

    public static final Supplier<ConnectionConfigType<ChemicalConduitConnectionConfig>> CHEMICAL_CONNECTION_CONFIG = CONDUIT_CONNECTION_CONFIG_TYPES
            .register("chemical", () -> ChemicalConduitConnectionConfig.TYPE);

    public static final DataComponentType<EnderChemicalFilter> CHEMICAL_FILTER = registerComponent("chemical_filter",
            EnderChemicalFilter.CODEC, EnderChemicalFilter.STREAM_CODEC);

    public static final DeferredItem<EnderChemicalFilterItem> BASIC_CHEMICAL_FILTER = ITEMS.registerItem(
            "basic_chemical_filter",
            props -> new EnderChemicalFilterItem(props, EnderChemicalFilterItem.Type.BASIC));

    public static final DeferredHolder<MenuType<?>, MenuType<EnderChemicalFilterMenu>> CHEMICAL_FILTER_MENU = MENUS
            .register("chemical_filter", EnderChemicalFilterItem.Type.BASIC::openMenu);

    /**
     * Capability lookups for Mekanism chemicals.
     * The block/item capabilities are backed by Mekanism's own
     * {@code mekanism.common.capabilities.Capabilities#CHEMICAL} multi type capability.
     */
    public static class Capabilities {
        public static final ItemCapability<ChemicalFilter, Void> CHEMICAL_FILTER = ItemCapability
                .createVoid(EnderIO.id("chemical_filter"), ChemicalFilter.class);

        public static final BlockCapability<ResourceHandler<ChemicalResource>, Direction> CHEMICAL = mekanism.common.capabilities.Capabilities.CHEMICAL
                .block();

        public static final ItemCapability<ResourceHandler<ChemicalResource>, ItemAccess> CHEMICAL_ITEM = mekanism.common.capabilities.Capabilities.CHEMICAL
                .item();
    }

    // region Conduit Keys

    public static final ResourceKey<Conduit<?, ?>> CHEMICAL = ResourceKey.create(EnderIORegistries.Keys.CONDUIT,
            EnderIO.id("chemical"));
    public static final ResourceKey<Conduit<?, ?>> PRESSURIZED_CHEMICAL = ResourceKey
            .create(EnderIORegistries.Keys.CONDUIT, EnderIO.id("pressurized_chemical"));
    public static final ResourceKey<Conduit<?, ?>> ENDER_CHEMICAL = ResourceKey
            .create(EnderIORegistries.Keys.CONDUIT, EnderIO.id("ender_chemical"));

    // endregion

    private static final TagKey<Item> OSMIUM = ItemTags
            .create(Identifier.fromNamespaceAndPath("c", "ingots/osmium"));

    @Override
    public void initialize(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        MENUS.register(modEventBus);
        CONDUIT_TYPES.register(modEventBus);
        CONDUIT_CONNECTION_CONFIG_TYPES.register(modEventBus);
        DATA_COMPONENT_TYPES.register(modEventBus);
        modEventBus.addListener(this::registerCapabilities);
        modEventBus.addListener(this::addToCreativeTabs);
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerItem(
                Capabilities.CHEMICAL_FILTER,
                EnderChemicalFilterItem.CHEMICAL_FILTER_PROVIDER,
                BASIC_CHEMICAL_FILTER.get()
        );

        event.registerItem(
                EnderIOCapabilities.FILTER_MENU_PROVIDER,
                AbstractFilterItem.FILTER_MENU_PROVIDER,
                BASIC_CHEMICAL_FILTER.get()
        );
    }

    private void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == EnderIOAPI.MAIN_CREATIVE_TAB) {
            event.insertAfter(EIOItems.BASIC_SOUL_FILTER.get().getDefaultInstance(),
                    BASIC_CHEMICAL_FILTER.get().getDefaultInstance(),
                    CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        }
    }

    @Override
    public void bootstrapConduits(BootstrapContext<Conduit<?, ?>> context) {
        context.register(CHEMICAL, new ChemicalConduit(EnderIO.id("block/conduit/chemical"),
                Component.translatable(ConduitApi.INSTANCE.makeDescriptionId(CHEMICAL)), 750));
        context.register(PRESSURIZED_CHEMICAL, new ChemicalConduit(EnderIO.id("block/conduit/pressurized_chemical"),
                Component.translatable(ConduitApi.INSTANCE.makeDescriptionId(PRESSURIZED_CHEMICAL)), 2_000));
        context.register(ENDER_CHEMICAL, new ChemicalConduit(EnderIO.id("block/conduit/ender_chemical"),
                Component.translatable(ConduitApi.INSTANCE.makeDescriptionId(ENDER_CHEMICAL)), 64_000));
    }

    @Override
    public void buildConduitConditions(BiConsumer<ResourceKey<?>, ICondition> conditions) {
        conditions.accept(CHEMICAL, CONDITION);
        conditions.accept(PRESSURIZED_CHEMICAL, CONDITION);
        conditions.accept(ENDER_CHEMICAL, CONDITION);
    }

    @Override
    public void buildRecipes(HolderLookup.Provider lookupProvider, RecipeOutput recipeOutput) {
        var mekRecipeOutput = recipeOutput.withConditions(CONDITION);

        var items = lookupProvider.lookupOrThrow(Registries.ITEM);
        var chemicalConduit = lookupProvider.holderOrThrow(CHEMICAL);
        var pressurizedChemicalConduit = lookupProvider.holderOrThrow(PRESSURIZED_CHEMICAL);
        var enderChemicalConduit = lookupProvider.holderOrThrow(ENDER_CHEMICAL);

        ShapedRecipeBuilder
                .shaped(items, RecipeCategory.BUILDING_BLOCKS, ConduitApi.INSTANCE.getConduitStackTemplate(chemicalConduit, 3))
                .pattern("BBB")
                .pattern("III")
                .pattern("BBB")
                .define('B', EIOItems.CONDUIT_BINDER)
                .define('I', mekItem("basic_pressurized_tube"))
                .unlockedBy("has_ingredient", InventoryChangeTrigger.TriggerInstance.hasItems(EIOItems.CONDUIT_BINDER))
                .save(mekRecipeOutput, EnderIO.id("mek_basic_pressurized_tube").toString());

        ShapedRecipeBuilder
                .shaped(items, RecipeCategory.BUILDING_BLOCKS,
                        ConduitApi.INSTANCE.getConduitStackTemplate(pressurizedChemicalConduit, 3))
                .pattern("BBB")
                .pattern("III")
                .pattern("BBB")
                .define('B', EIOItems.CONDUIT_BINDER)
                .define('I', mekItem("advanced_pressurized_tube"))
                .unlockedBy("has_ingredient", InventoryChangeTrigger.TriggerInstance.hasItems(EIOItems.CONDUIT_BINDER))
                .save(mekRecipeOutput, EnderIO.id("mek_advanced_pressurized_tube").toString());

        ShapedRecipeBuilder
                .shaped(items, RecipeCategory.BUILDING_BLOCKS,
                        ConduitApi.INSTANCE.getConduitStackTemplate(enderChemicalConduit, 3))
                .pattern("BBB")
                .pattern("III")
                .pattern("BBB")
                .define('B', EIOItems.CONDUIT_BINDER)
                .define('I', mekItem("elite_pressurized_tube"))
                .unlockedBy("has_ingredient", InventoryChangeTrigger.TriggerInstance.hasItems(EIOItems.CONDUIT_BINDER))
                .save(mekRecipeOutput, EnderIO.id("mek_elite_pressurized_tube").toString());

        ShapedRecipeBuilder
                .shaped(items, RecipeCategory.BUILDING_BLOCKS,
                        ConduitApi.INSTANCE.getConduitStackTemplate(pressurizedChemicalConduit, 8))
                .pattern("CCC")
                .pattern("CUC")
                .pattern("CCC")
                .define('C', ConduitIngredient.of(chemicalConduit))
                .define('U', mekItem("alloy_infused"))
                .unlockedBy("has_ingredient", InventoryChangeTrigger.TriggerInstance.hasItems(EIOItems.CONDUIT_BINDER))
                .save(mekRecipeOutput, EnderIO.id("mek_basic_pressurized_tube_upgrade").toString());

        ShapedRecipeBuilder
                .shaped(items, RecipeCategory.BUILDING_BLOCKS, ConduitApi.INSTANCE.getConduitStackTemplate(enderChemicalConduit, 8))
                .pattern("CCC")
                .pattern("CUC")
                .pattern("CCC")
                .define('C', ConduitIngredient.of(pressurizedChemicalConduit))
                .define('U', mekItem("alloy_reinforced"))
                .unlockedBy("has_ingredient", InventoryChangeTrigger.TriggerInstance.hasItems(EIOItems.CONDUIT_BINDER))
                .save(mekRecipeOutput, EnderIO.id("mek_advanced_pressurized_tube_upgrade").toString());

        ShapedRecipeBuilder
                .shaped(items, RecipeCategory.MISC, BASIC_CHEMICAL_FILTER.get())
                .pattern(" P ")
                .pattern("POP")
                .pattern(" P ")
                .define('P', Items.PAPER)
                .define('O', OSMIUM)
                .unlockedBy("has_ingredient", InventoryChangeTrigger.TriggerInstance.hasItems(Items.PAPER))
                .save(mekRecipeOutput, EnderIO.id("mek_chemical_filter").toString());
    }

    private static Item mekItem(String path) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM
                .getValue(Identifier.fromNamespaceAndPath("mekanism", path));
    }

    // Creates the object immediately to ensure we can use it for item creation.
    private static <T> DataComponentType<T> registerComponent(String name, Codec<T> codec,
            StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec) {
        var componentType = DataComponentType.<T>builder().persistent(codec).networkSynchronized(streamCodec).build();
        DATA_COMPONENT_TYPES.register(name, () -> componentType);
        return componentType;
    }
}
