package net.fluorineuck.hexxybuddy.casting.actions.battles;

import at.petrak.hexcasting.api.casting.RenderedSpell;
import at.petrak.hexcasting.api.casting.castables.SpellAction;
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment;
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage;
import at.petrak.hexcasting.api.casting.iota.*;
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota;
import at.petrak.hexcasting.api.misc.MediaConstants;
import net.fluorineuck.hexxybuddy.battle.DigitalDeck;
import net.fluorineuck.hexxybuddy.battle.Duels;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import ram.talia.moreiotas.api.casting.iota.ItemStackIota;

abstract class DuelSpell implements SpellAction {
    private final boolean accepting;

    DuelSpell(boolean accepting) { this.accepting = accepting; }
    @Override public int getArgc() { return 3; }

    @Override
    public Result execute(List<? extends Iota> args, CastingEnvironment env) {
        if (!(args.get(0) instanceof EntityIota agent))
            throw MishapInvalidIota.ofType(args.get(0), 2, "entity");
        if (!(args.get(1) instanceof ItemStackIota deck))
            throw MishapInvalidIota.ofType(args.get(1), 1, "item_stack");
        if (!(args.get(2) instanceof EntityIota target))
            throw MishapInvalidIota.ofType(args.get(2), 0, "entity");
        if (!(env.getCastingEntity() instanceof ServerPlayer owner)
                || !(agent.getEntity(env.getWorld()) instanceof LivingEntity actor)
                || !(target.getEntity(env.getWorld()) instanceof LivingEntity opponent))
            return result(null);
        env.assertEntityInRange(actor);
        env.assertEntityInRange(opponent);
        var cards = DigitalDeck.read(deck.getItemStack());
        if (cards == null || !env.hasEditPermissionsAt(actor.blockPosition())
                || !env.hasEditPermissionsAt(opponent.blockPosition())) return result(null);
        return result(Duels.prepare(owner, actor, opponent, cards, accepting));
    }

    // Do not send challenges or consume invitations while Hex is only simulating.
    private Result result(BooleanSupplier operation) {
        return new Result(new RenderedSpell() {
            @Override public void cast(CastingEnvironment env) {
                if (operation != null) operation.getAsBoolean();
            }

            @Override public CastingImage cast(CastingEnvironment env, CastingImage image) {
                boolean ok = operation != null && operation.getAsBoolean();
                return image.copy(image.getStack().appended(new BooleanIota(ok)), image.getParenCount(),
                    image.getParenthesized(), image.getEscapeNext(), image.getSimulateNext(),
                    image.getOpsConsumed(), image.getComponents());
            }
        }, operation == null ? 0 : 100L * MediaConstants.DUST_UNIT, List.of(), 1);
    }
}
