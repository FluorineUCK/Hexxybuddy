package net.fluorineuck.hexxybuddy.casting.actions.buddycards;

import at.petrak.hexcasting.api.casting.castables.ConstMediaAction;
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment;
import at.petrak.hexcasting.api.casting.iota.BooleanIota;
import at.petrak.hexcasting.api.casting.iota.Iota;
import com.wildcard.buddycards.item.BuddycardItem;
import java.util.List;
import ram.talia.moreiotas.api.casting.iota.ItemStackIota;

public final class OpMatches implements ConstMediaAction {
    @Override
    public int getArgc() { return 2; }

    @Override
    public List<Iota> execute(List<? extends Iota> args, CastingEnvironment env) {
        if (!(args.get(0) instanceof ItemStackIota x) || !(args.get(1) instanceof ItemStackIota y))
            return List.of(new BooleanIota(false));
        var a = x.getItemStack();
        var b = y.getItemStack();
        // Mirror EnderlingEntity.cardsMatch, not ItemStack.matches (which checks count).
        return List.of(new BooleanIota(a.getItem() instanceof BuddycardItem && a.is(b.getItem())
            && BuddycardItem.getFoil(a) == BuddycardItem.getFoil(b)
            && BuddycardItem.getGrade(a) == BuddycardItem.getGrade(b)));
    }
}
