package goldforge.worker;

import forge.deck.Deck;

/**
 * Input handed to a game runner inside the seeded, bounded worker thread.
 */
record GameRunInput(WorkerRequest request, Deck deck1, Deck deck2) {
}
