package ru.mrbrein.orescanner.proxy;

import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import ru.mrbrein.orescanner.client.OreScannerClient;
import ru.mrbrein.orescanner.command.CommandReloadOres;
import ru.mrbrein.orescanner.config.ScannerConfig;
import ru.mrbrein.orescanner.data.OreRegistry;

import java.io.File;

public final class ClientProxy extends CommonProxy {
    private File scannerDirectory;

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        scannerDirectory = new File(event.getModConfigurationDirectory(), "OreScanner");
        ScannerConfig.initialize(scannerDirectory);
    }

    @Override
    public void init(FMLInitializationEvent event) {
        // Load the configurable block list only after all mods have registered their blocks.
        OreRegistry oreRegistry = new OreRegistry(scannerDirectory);
        oreRegistry.reload();

        OreScannerClient scanner = new OreScannerClient(oreRegistry);
        scanner.register();

        ClientCommandHandler.instance.registerCommand(new CommandReloadOres(scanner));
    }
}
