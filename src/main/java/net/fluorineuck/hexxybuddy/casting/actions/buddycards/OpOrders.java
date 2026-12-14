package net.fluorineuck.hexxybuddy.casting.actions.buddycards;

import at.petrak.hexcasting.api.casting.castables.ConstMediaAction;
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment;
import at.petrak.hexcasting.api.casting.iota.EntityIota;
import at.petrak.hexcasting.api.casting.iota.Iota;
import at.petrak.hexcasting.api.casting.iota.ListIota;
import at.petrak.hexcasting.api.casting.iota.NullIota;
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota;
import com.wildcard.buddycards.entity.EnderlingEntity;
import com.wildcard.buddycards.item.BuddycardItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import ram.talia.moreiotas.api.casting.iota.ItemStackIota;

public final class OpOrders implements ConstMediaAction {
    @Override
    public int getArgc() { return 1; }

    @Override
    public List<Iota> execute(List<? extends Iota> args, CastingEnvironment env) {
        if (!(args.getFirst() instanceof EntityIota ref))
            throw MishapInvalidIota.ofType(args.getFirst(), 0, "entity");
        var target = ref.getEntity(env.getWorld());
        if (!(target instanceof EnderlingEntity mob) || !mob.isAlive())
            return List.of(new NullIota());
        env.assertEntityInRange(mob);

        // Read the server's snapshot, never the translated lore or the hidden rewards.
        var snapshot = new CompoundTag();
        mob.addAdditionalSaveData(snapshot);
        var trades = snapshot.getList("GoalTrades", Tag.TAG_COMPOUND);
        List<Iota> cards = new ArrayList<>();
        for (int i = 0; i < trades.size(); i++) {
            var goal = trades.getCompound(i).getCompound("Goal");
            var stack = ItemStack.parseOptional(env.getWorld().registryAccess(), goal);
            if (stack.getItem() instanceof BuddycardItem)
                cards.add(ItemStackIota.createFiltered(stack));
        }
        return List.of(new ListIota(cards));
    }
}
