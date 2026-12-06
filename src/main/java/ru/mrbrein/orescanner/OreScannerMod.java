package ru.mrbrein.orescanner;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.mrbrein.orescanner.proxy.CommonProxy;

@Mod(
        modid = OreScannerMod.MODID,
        name = OreScannerMod.NAME,
        version = OreScannerMod.VERSION,
        acceptedMinecraftVersions = "[1.12.2]",
        acceptableRemoteVersions = "*"
)
public final class OreScannerMod {
    public static final String MODID = "orescanner";
    public static final String NAME = "Ore Scanner";
    public static final String VERSION = "1.0.1";

    public static final Logger LOGGER = LogManager.getLogger(MODID);

    @SidedProxy(
            clientSide = "ru.mrbrein.orescanner.proxy.ClientProxy",
            serverSide = "ru.mrbrein.orescanner.proxy.CommonProxy"
    )
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        proxy.preInit(event);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init(event);
    }
}
