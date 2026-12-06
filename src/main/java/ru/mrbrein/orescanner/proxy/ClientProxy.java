package ru.mrbrein.orescanner.proxy;

import net.minecraftforge.client.ClientCommandHandler;
import ru.mrbrein.orescanner.client.OreScannerClient;
import ru.mrbrein.orescanner.command.CommandReloadOres;
import ru.mrbrein.orescanner.config.ScannerConfig;
import ru.mrbrein.orescanner.data.OreRegistry;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

import java.io.File;

public final class ClientProxy extends CommonProxy {
    @Override
    public void preInit(FMLPreInitializationEvent event) {
        File scannerDirectory = new File(event.getModConfigurationDirectory(), "OreScanner");
        ScannerConfig.initialize(scannerDirectory);

        OreRegistry oreRegistry = new OreRegistry(scannerDirectory);
        oreRegistry.reload();

        OreScannerClient scanner = new OreScannerClient(oreRegistry);
        scanner.register();

        ClientCommandHandler.instance.registerCommand(new CommandReloadOres(scanner));
    }
}
