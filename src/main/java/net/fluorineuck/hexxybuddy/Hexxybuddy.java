package net.fluorineuck.hexxybuddy;

import net.fluorineuck.hexxybuddy.battle.Duels;
import net.neoforged.neoforge.common.NeoForge;
import net.fluorineuck.hexxybuddy.registry.HexxybuddyActions;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(Hexxybuddy.MOD_ID)
public final class Hexxybuddy {
    public static final String MOD_ID = "hexxybuddy";

    public Hexxybuddy(IEventBus bus) {
        HexxybuddyActions.register(bus);
        NeoForge.EVENT_BUS.register(new Duels());
    }
}
