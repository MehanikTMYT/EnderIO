package com.enderio.modded_conduits.common.modules.mekanism.chemical;

import com.enderio.enderio.api.conduits.Conduit;
import com.enderio.enderio.api.conduits.connection.ConduitBlockConnection;
import com.enderio.enderio.api.conduits.connection.path.ConduitConnectionPath;
import com.enderio.enderio.api.conduits.network.ConduitNetwork;
import com.enderio.enderio.api.conduits.ticker.ConduitTickerBase;
import com.enderio.modded_conduits.common.modules.mekanism.MekanismModule;
import com.google.common.collect.Maps;
import mekanism.api.chemical.ChemicalResource;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public class ChemicalTicker extends ConduitTickerBase<ChemicalConduit> {

    public static final ChemicalTicker INSTANCE = new ChemicalTicker();

    private ChemicalTicker() {
        super(MekanismModule.TYPE_CHEMICAL::get);
    }

    @Override
    protected void tickNetwork(ServerLevel level, ConduitNetwork network, List<Holder<Conduit<?, ?>>> tickableConduits) {
        Map<ConduitConnectionPath, Long> insertedPerPath = Maps.newHashMap();

        for (var channel : network.allChannels()) {
            for (var extractConnection : network.extractConnections(channel)) {
                var insertPaths = network.insertConnectionsFrom(extractConnection);
                if (insertPaths.isEmpty()) {
                    continue;
                }

                ResourceHandler<ChemicalResource> extractHandler = extractConnection
                        .getSidedCapability(MekanismModule.Capabilities.CHEMICAL);
                if (extractHandler == null) {
                    continue;
                }

                var extractConduit = extractConnection.node().conduit(conduitType());
                final long transferRate = extractConduit.value().transferRatePerTick()
                        * conduitType().getTickRate(extractConduit);

                long remaining = transferRate;

                for (int i = 0; i < extractHandler.size() && remaining > 0; i++) {
                    ChemicalResource resource = extractHandler.getResource(i);
                    if (resource.isEmpty()) {
                        continue;
                    }

                    remaining = doChemicalTransfer(resource, remaining, extractConnection, insertPaths,
                            insertedPerPath);
                }
            }
        }
    }

    private long doChemicalTransfer(ChemicalResource resource, long maxTransfer, ConduitBlockConnection extractConnection,
            List<ConduitConnectionPath> insertPaths, Map<ConduitConnectionPath, Long> insertedPerPath) {

        var extractHandler = Objects
                .requireNonNull(extractConnection.getSidedCapability(MekanismModule.Capabilities.CHEMICAL));

        try (Transaction transaction = Transaction.openRoot()) {
            int maxExtract;
            try (Transaction nestedTransaction = Transaction.open(transaction)) {
                maxExtract = extractHandler.extract(resource, (int) Math.min(maxTransfer, Integer.MAX_VALUE),
                        nestedTransaction);
            }

            if (maxExtract <= 0) {
                return maxTransfer;
            }

            // Test the extracted chemical against the extract filter.
            var extractFilter = extractConnection.inventory()
                    .getStackInSlot(ChemicalConduit.EXTRACT_FILTER_SLOT)
                    .getCapability(MekanismModule.Capabilities.CHEMICAL_FILTER);

            if (extractFilter != null) {
                var filteredStack = extractFilter.test(extractHandler, resource.toStack(maxExtract));
                if (filteredStack.isEmpty()) {
                    return maxTransfer;
                }

                maxExtract = filteredStack.amount();
            }

            // Insert into any available blocks
            for (var insertPath : insertPaths) {
                var insertConnection = insertPath.end();
                final long maxInsertSpeed = insertPath.property(ChemicalConduit.PATH_MAX_TRANSFER_RATE);

                // Calculate remaining 'speed' for this path
                long remaining = maxInsertSpeed - insertedPerPath.getOrDefault(insertPath, 0L);
                if (remaining <= 0) {
                    continue;
                }

                ResourceHandler<ChemicalResource> insertHandler = insertConnection
                        .getSidedCapability(MekanismModule.Capabilities.CHEMICAL);
                if (insertHandler == null) {
                    continue;
                }

                int amountToInsert = (int) Math.min(maxExtract, remaining);

                // Test the chemical against the insert filter.
                var insertFilter = insertConnection.inventory()
                        .getStackInSlot(ChemicalConduit.INSERT_FILTER_SLOT)
                        .getCapability(MekanismModule.Capabilities.CHEMICAL_FILTER);

                if (insertFilter != null) {
                    var filteredStack = insertFilter.test(insertHandler, resource.toStack(amountToInsert));
                    if (filteredStack.isEmpty()) {
                        continue;
                    }

                    amountToInsert = filteredStack.amount();
                }

                // Attempt to transfer the chemical. The move helper opens its own nested
                // transaction, so a partial insert never loses the extracted remainder.
                int transferred = ResourceHandlerUtil.move(extractHandler, insertHandler,
                        candidate -> candidate.equals(resource), amountToInsert, transaction);

                // Deduct the transferred chemical from our maximum transfer.
                maxTransfer -= transferred;

                // Store the amount transferred in this path
                insertedPerPath.compute(insertPath, (k, v) -> v == null ? transferred : v + transferred);

                if (maxTransfer <= 0) {
                    break;
                }
            }

            transaction.commit();
            return maxTransfer;
        }
    }
}
