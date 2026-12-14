package net.fluorineuck.hexxybuddy.registry;

import at.petrak.hexcasting.api.casting.ActionRegistryEntry;
import at.petrak.hexcasting.api.casting.math.HexDir;
import at.petrak.hexcasting.api.casting.math.HexPattern;
import at.petrak.hexcasting.common.lib.hex.HexActions;
import net.fluorineuck.hexxybuddy.Hexxybuddy;
import net.fluorineuck.hexxybuddy.casting.actions.buddycards.OpCardInfo;
import net.fluorineuck.hexxybuddy.casting.actions.battles.OpChallenge;
import net.fluorineuck.hexxybuddy.casting.actions.battles.OpAcceptChallenge;
import net.fluorineuck.hexxybuddy.casting.actions.buddycards.OpMatches;
import net.fluorineuck.hexxybuddy.casting.actions.buddycards.OpOrders;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class HexxybuddyActions {
    private HexxybuddyActions() {}

    public static void register(IEventBus bus) {
        var actions = DeferredRegister.create(HexActions.REGISTRY, Hexxybuddy.MOD_ID);
        actions.register("orders", () -> new ActionRegistryEntry(
            HexPattern.fromAngleString("wqqwweewq", HexDir.EAST), new OpOrders()));
        actions.register("matches", () -> new ActionRegistryEntry(
            HexPattern.fromAngleString("weewwqqwe", HexDir.EAST), new OpMatches()));
        actions.register("card_info", () -> new ActionRegistryEntry(
            HexPattern.fromAngleString("wqweewqww", HexDir.EAST), new OpCardInfo()));
        actions.register("challenge", () -> new ActionRegistryEntry(
            HexPattern.fromAngleString("wqwwwewwdwwwwewwdqwqdwwewwwwdwwewwdeeeeeqqw", HexDir.SOUTH_WEST), new OpChallenge()));
        actions.register("accept_challenge", () -> new ActionRegistryEntry(
            HexPattern.fromAngleString("wwwwewqawwwwqwwawwwqawwawwaweqwedwwwweww", HexDir.SOUTH_EAST), new OpAcceptChallenge()));
        actions.register(bus);
    }

}
