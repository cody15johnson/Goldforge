package goldforge.worker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import forge.deck.Deck;

/**
 * Input handed to a game runner inside the seeded, bounded worker thread.
 */
record GameRunInput(WorkerRequest request, List<Deck> decks) {
    GameRunInput {
        Objects.requireNonNull(request, "request");
        if (decks == null || decks.size() != request.playerCount()) {
            throw new IllegalArgumentException("expected " + request.playerCount()
                    + " resolved decks, got " + (decks == null ? "null" : decks.size()));
        }
        for (final Deck deck : decks) {
            if (deck == null) {
                throw new IllegalArgumentException("resolved decks must not contain null");
            }
        }
        decks = Collections.unmodifiableList(new ArrayList<>(decks));
    }
}
