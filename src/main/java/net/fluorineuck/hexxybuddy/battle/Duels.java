package net.fluorineuck.hexxybuddy.battle;

import com.aelux.buddybattles.config.BuddyBattlesConfig;
import com.aelux.buddybattles.datapack.MobDeckLoader;
import com.aelux.buddybattles.deck.DeckSource;
import com.aelux.buddybattles.menu.BattleMenu;
import com.aelux.buddybattles.session.*;
import com.aelux.buddybattles.trigger.PendingChallengeManager;
import com.aelux.buddybattles.trigger.RebattleCooldownManager;
import com.wildcard.buddycards.entity.EnderlingEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public final class Duels {
    private static final BattleSessionManager SESSIONS = BattleSessionManager.INSTANCE;
    private static final RebattleCooldownManager COOLDOWN = RebattleCooldownManager.INSTANCE;

    // Server thread only. Never retain a world or entity across an invitation.
    private record Key(UUID recipient, UUID actor) {}
    private record Invitation(UUID owner, ItemStack[] cards, long expires) {}
    private static final Map<Key, Invitation> invitations = new HashMap<>();
    // Native tryAccept is destructive. Observe the interaction for preflight only;
    // Buddy Battles remains the authority on the actual challenge and its deck.
    private static final Map<Key, Long> nativeHints = new HashMap<>();

    static void award(ServerPlayer player, String path) {
        var advancement = player.server.getAdvancements().get(
            ResourceLocation.fromNamespaceAndPath("hexxybuddy", path));
        if (advancement != null) player.getAdvancements().award(advancement, "done");
    }

    private static long expiry() {
        return BuddyBattlesConfig.challengeExpirySeconds.get() * 1000L;
    }

    private static boolean free(LivingEntity entity) {
        return entity.isAlive() && !entity.isSpectator() && !SESSIONS.isInBattle(entity.getUUID());
    }

    private static boolean valid(ServerPlayer owner, LivingEntity actor, LivingEntity other) {
        return owner.isAlive() && !owner.isSpectator() && !owner.hasDisconnected()
            && owner.level() == actor.level() && actor.level() == other.level()
            && actor != other && owner != other && (!(actor instanceof Player) || actor == owner)
            && free(actor) && free(other) && owner.canInteractWithEntity(actor, 0)
            && owner.canInteractWithEntity(other, 0);
    }

    public static BooleanSupplier prepare(ServerPlayer owner, LivingEntity actor, LivingEntity other,
                                          ItemStack[] cards, boolean accepting) {
        if (!valid(owner, actor, other)) return null;
        BooleanSupplier task;
        if (accepting) {
            task = accept(owner, actor, other, cards);
        } else if (other instanceof ServerPlayer recipient) {
            task = invite(owner, actor, recipient, cards);
        } else {
            task = npc(owner, actor, other, cards);
        }
        return task == null ? null : () -> valid(owner, actor, other) && task.getAsBoolean();
    }

    private static BooleanSupplier npc(ServerPlayer owner, LivingEntity actor, LivingEntity other,
                                       ItemStack[] cards) {
        int seconds = BuddyBattlesConfig.rebattleCooldownSeconds.get();
        if (COOLDOWN.secondsRemaining(owner.getUUID(), other.getUUID(), seconds) > 0) return null;
        Supplier<BattleParticipant> create;
        if (other instanceof Villager v && !v.isBaby() && BuddyBattlesConfig.enableVillagerDuels.get()) {
            create = () -> new VillagerParticipant(v);
        } else if (other instanceof Piglin pig && !pig.isBaby() && BuddyBattlesConfig.enablePiglinDuels.get()
                && !MobDeckLoader.PIGLIN.getPool().isEmpty()) {
            create = () -> new MobParticipant(pig, MobDeckLoader.PIGLIN);
        } else if (other instanceof EnderlingEntity mob && BuddyBattlesConfig.enableEnderlingDuels.get()
                && !MobDeckLoader.ENDERLING.getPool().isEmpty()) {
            create = () -> new MobParticipant(mob, MobDeckLoader.ENDERLING);
        } else return null;

        // Native constructors freeze the NPC, so instantiate only after Hex pays.
        return () -> {
            if (COOLDOWN.secondsRemaining(owner.getUUID(), other.getUUID(), seconds) > 0) return false;
            var nativeSide = create.get();
            if (nativeSide.getDeck().length == 0) {
                nativeSide.onBattleEnded(false, true);
                return false;
            }
            start(new ProxyParticipant(owner, actor, other, cards, false), nativeSide);
            COOLDOWN.recordBattleStart(owner.getUUID(), other.getUUID(), seconds);
            if (other instanceof Villager v)
                v.getGossips().add(owner.getUUID(), GossipType.MINOR_NEGATIVE, 25);
            award(owner, "ai_mob");
            return true;
        };
    }

    private static BooleanSupplier invite(ServerPlayer owner, LivingEntity actor, ServerPlayer recipient,
                                          ItemStack[] cards) {
        var key = new Key(recipient.getUUID(), actor.getUUID());
        if (active(key) != null || invitations.values().stream().anyMatch(i ->
                i.owner.equals(owner.getUUID()) && i.expires > System.currentTimeMillis())) return null;
        return () -> {
            if (active(key) != null || recipient.hasDisconnected()) return false;
            invitations.put(key, new Invitation(owner.getUUID(), cards, System.currentTimeMillis() + expiry()));
            recipient.displayClientMessage(Component.translatable("hexxybuddy.challenge",
                owner.getName(), ProxyParticipant.name(actor)), false);
            owner.displayClientMessage(Component.translatable("misc.buddybattles.challenge_sent",
                recipient.getName()), true);
            award(owner, "ai_player");
            return true;
        };
    }

    private static Invitation active(Key key) {
        var invite = invitations.get(key);
        return invite != null && invite.expires > System.currentTimeMillis() ? invite : null;
    }

    private static ServerPlayer sender(Invitation invite, LivingEntity challenger, ServerPlayer recipient) {
        var player = recipient.serverLevel().getEntity(invite.owner);
        return player instanceof ServerPlayer p && valid(p, challenger, recipient) ? p : null;
    }

    private static BooleanSupplier accept(ServerPlayer owner, LivingEntity actor, LivingEntity other,
                                          ItemStack[] cards) {
        var key = new Key(owner.getUUID(), other.getUUID());
        var invite = active(key);
        if (invite != null) {
            var sender = sender(invite, other, owner);
            if (sender == null || actor == sender) return null;
            return () -> {
                if (active(key) != invite || sender(invite, other, owner) != sender) return false;
                invitations.remove(key);
                start(new ProxyParticipant(sender, other, actor, invite.cards, true),
                      new ProxyParticipant(owner, actor, other, cards, false));
                return true;
            };
        }
        if (!(other instanceof ServerPlayer player)
                || nativeHints.getOrDefault(key, 0L) <= System.currentTimeMillis()) return null;
        return () -> {
            nativeHints.remove(key);
            var pending = PendingChallengeManager.INSTANCE.tryAccept(key.recipient, key.actor, expiry());
            if (pending.isEmpty()) return false;
            var deck = pending.get().challengerDeck();
            if (DigitalDeck.read(deck) == null) return false;
            start(new PlayerParticipant(player, deck), new ProxyParticipant(owner, actor, other, cards, false));
            return true;
        };
    }

    private static void start(BattleParticipant first, BattleParticipant second) {
        // Closing a stale BattleMenu after registration interrupts the NEW duel.
        if (first instanceof PlayerParticipant human && human.getPlayer().containerMenu instanceof BattleMenu)
            human.getPlayer().closeContainer();
        if (second instanceof PlayerParticipant human && human.getPlayer().containerMenu instanceof BattleMenu)
            human.getPlayer().closeContainer();
        var session = SESSIONS.start(first, second);
        try {
            if (first instanceof PlayerParticipant human) human.openBattleScreen();
            if (second instanceof PlayerParticipant human) human.openBattleScreen();
            session.beginGame();
        } catch (RuntimeException failure) {
            session.interrupt();
            throw failure;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onReply(EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getEntity() instanceof ServerPlayer player)
                || !(event.getTarget() instanceof LivingEntity actor)
                || !(event.getItemStack().getItem() instanceof DeckSource)) return;
        var key = new Key(player.getUUID(), actor.getUUID());
        var invite = active(key);
        if (invite == null) return;
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
        var sender = sender(invite, actor, player);
        if (sender == null || DigitalDeck.read(event.getItemStack()) == null) return;
        invitations.remove(key);
        start(new ProxyParticipant(sender, actor, player, invite.cards, true),
              new PlayerParticipant(player, event.getItemStack()));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public void observeNative(EntityInteract event) {
        if (!event.isCanceled() || event.getCancellationResult() != InteractionResult.SUCCESS
                || event.getHand() != InteractionHand.MAIN_HAND
                || !(event.getEntity() instanceof ServerPlayer from)
                || !(event.getTarget() instanceof ServerPlayer to)
                || !(event.getItemStack().getItem() instanceof DeckSource source)
                || source.isEmpty(event.getItemStack())) return;
        var key = new Key(to.getUUID(), from.getUUID());
        if (free(from) && free(to) && active(new Key(key.actor, key.recipient)) == null)
            nativeHints.put(key, System.currentTimeMillis() + expiry());
        else nativeHints.remove(new Key(key.actor, key.recipient));
    }

    @SubscribeEvent
    public void expire(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 20 != 0) return;
        long now = System.currentTimeMillis();
        invitations.values().removeIf(i -> i.expires <= now);
        nativeHints.values().removeIf(t -> t <= now);
    }

    @SubscribeEvent
    public void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        var id = event.getEntity().getUUID();
        invitations.entrySet().removeIf(e -> e.getKey().recipient.equals(id) || e.getValue().owner.equals(id));
        nativeHints.keySet().removeIf(k -> k.recipient.equals(id) || k.actor.equals(id));
    }

    @SubscribeEvent
    public void stop(ServerStoppingEvent event) {
        invitations.clear();
        nativeHints.clear();
    }
}
