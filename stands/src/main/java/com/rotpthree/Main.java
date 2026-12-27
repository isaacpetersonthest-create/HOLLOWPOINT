package com.rotpthree;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Main.ID)
public class Main {
    public static final String ID = "rotpthree";

    public Main() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        Stands.ACTIONS.register(bus);
        Stands.STANDS.register(bus);
        Net.init();
    }
}
