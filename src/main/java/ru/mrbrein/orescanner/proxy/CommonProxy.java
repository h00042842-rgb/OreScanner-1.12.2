package ru.mrbrein.orescanner.proxy;

import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

/** Empty proxy used on a dedicated server. The scanner itself is client-side. */
public class CommonProxy {
    public void preInit(FMLPreInitializationEvent event) {
        // Intentionally empty.
    }

    public void init(FMLInitializationEvent event) {
        // Intentionally empty.
    }
}
