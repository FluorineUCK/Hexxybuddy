package net.fluorineuck.hexxybuddy.casting.actions.buddycards;

import at.petrak.hexcasting.api.casting.castables.ConstMediaAction;
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment;
import at.petrak.hexcasting.api.casting.iota.*;
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota;
import com.wildcard.buddycards.item.BuddycardItem;
import java.util.List;
import ram.talia.moreiotas.api.casting.iota.ItemStackIota;
import ram.talia.moreiotas.api.casting.iota.StringIota;

public final class OpCardInfo implements ConstMediaAction {
    @Override
    public int getArgc() { return 1; }

    @Override
    public List<Iota> execute(List<? extends Iota> args, CastingEnvironment env) {
        if (!(args.getFirst() instanceof ItemStackIota item))
            throw MishapInvalidIota.ofType(args.getFirst(), 0, "item_stack");
        var stack = item.getItemStack();
        if (!(stack.getItem() instanceof BuddycardItem card)) return List.of(new NullIota());
        return List.of(new ListIota(List.of(
            StringIota.make(card.getSet().getName()),
            new DoubleIota(card.getCardNumber()),
            new DoubleIota(BuddycardItem.getFoil(stack)),
            new DoubleIota(BuddycardItem.getGrade(stack)))));
    }
}
