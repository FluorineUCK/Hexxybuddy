package net.fluorineuck.hexxybuddy.battle;

import com.aelux.buddybattles.config.BuddyBattlesConfig;
import com.aelux.buddybattles.deck.DeckboxContainer;
import com.aelux.buddybattles.deck.DeckSource;
import com.aelux.buddybattles.engine.CardBattleStatsRegistry;
import com.wildcard.buddycards.item.BuddycardItem;
import java.util.HashMap;
import net.minecraft.world.item.ItemStack;

public final class DigitalDeck {
    private DigitalDeck() {}

    // Apply DeckboxMenu.DeckSlot restrictions even to deserialized iotas.
    public static ItemStack[] read(ItemStack stack) {
        if (stack.getCount() != 1 || !(stack.getItem() instanceof DeckSource source)) return null;
        var cards = source.getCards(stack);
        if (cards.length == 0 || cards.length > DeckboxContainer.SIZE) return null;
        var counts = new HashMap<BuddycardItem, Integer>();
        var result = new ItemStack[cards.length];
        for (int i = 0; i < cards.length; i++) {
            var card = cards[i];
            if (card.getCount() != 1 || !(card.getItem() instanceof BuddycardItem item)
                    || CardBattleStatsRegistry.get(card).isEmpty()
                    || counts.merge(item, 1, Integer::sum) > BuddyBattlesConfig.maxCopiesFor(item.getRarity()))
                return null;
            result[i] = card.copy();
        }
        return result;
    }
}
