package net.fluorineuck.hexxybuddy.battle;

import com.aelux.buddybattles.ai.MobBattleAI;
import com.aelux.buddybattles.session.BattleParticipant;
import com.aelux.buddybattles.session.BattleSession;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class ProxyParticipant implements BattleParticipant {
    private final ServerPlayer owner;
    private final LivingEntity actor;
    private final LivingEntity opponent;
    private final ItemStack[] cards;
    private final boolean challengedPlayer;
    private BattleSession session;
    private MobBattleAI ai;

    ProxyParticipant(ServerPlayer owner, LivingEntity actor, LivingEntity opponent,
                     ItemStack[] cards, boolean challengedPlayer) {
        this.owner = owner;
        this.actor = actor;
        this.opponent = opponent;
        this.cards = cards;
        this.challengedPlayer = challengedPlayer;
    }

    static Component name(LivingEntity actor) {
        return actor.getDisplayName().copy().append(Component.literal(" [AI]").withStyle(ChatFormatting.GOLD));
    }

    @Override public UUID getParticipantId() { return actor.getUUID(); }
    @Override public Component getDisplayName() { return name(actor); }
    @Override public boolean isAI() { return true; }
    @Override public void markDirty() {}
    @Override public ItemStack[] getDeck() { return cards; }

    @Override
    public void attachSession(BattleSession session) {
        this.session = session;
        this.ai = new MobBattleAI(session, this);
    }

    // Also called from the CCBSMP V2 adapter while Hotai suppresses native ticks.
    public boolean hexxybuddyProxyValid() {
        return actor.isAlive() && opponent.isAlive() && owner.isAlive() && !owner.hasDisconnected()
            && actor.level() == opponent.level() && actor.level() == owner.level()
            && (!(opponent instanceof ServerPlayer player) || !player.hasDisconnected());
    }

    @Override
    public void tick() {
        if (session.isEnded()) return;
        if (!hexxybuddyProxyValid()) session.interrupt();
        else ai.tick();
    }

    @Override
    public void onBattleEnded(boolean won, boolean interrupted) {
        if (interrupted || owner.hasDisconnected()) return;
        if (!won && challengedPlayer) Duels.award(owner, "ai_loss");
        owner.displayClientMessage(Component.translatable(
            won ? "hexxybuddy.won" : "hexxybuddy.lost", getDisplayName()), false);
    }
}
