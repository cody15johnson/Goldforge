package goldforge.worker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import forge.LobbyPlayer;
import forge.ai.LobbyPlayerAi;
import forge.deck.Deck;
import forge.game.Game;
import forge.game.GameEndReason;
import forge.game.GameOutcome;
import forge.game.GameRules;
import forge.game.GameType;
import forge.game.Match;
import forge.game.player.RegisteredPlayer;

/**
 * Runs a genuine two- or four-player, AI-vs-AI Commander game through Forge's normal game loop.
 */
final class ForgeGameRunner implements GameRunner {
    @Override
    public GameRunReport run(final BootstrapContext context, final GameRunInput input) {
        final WorkerRequest request = input.request();
        final List<Deck> decks = input.decks();
        final List<String> profiles = request.profiles();

        final List<RegisteredPlayer> configuredPlayers = new ArrayList<>(decks.size());
        for (int i = 0; i < decks.size(); i++) {
            final Deck deck = decks.get(i);
            final String name = playerName(i + 1, deck);
            final LobbyPlayerAi lobby = new LobbyPlayerAi(name, Collections.emptySet());
            lobby.setAiProfile(profiles.get(i));
            lobby.setRotateProfileEachGame(false);

            final RegisteredPlayer player = RegisteredPlayer.forCommander(deck).setPlayer(lobby);
            if (player.getStartingLife() != 40) {
                throw new IllegalStateException("Commander player " + (i + 1)
                        + " must start at 40 life, got " + player.getStartingLife());
            }
            configuredPlayers.add(player);
        }
        final List<RegisteredPlayer> players = Collections.unmodifiableList(configuredPlayers);

        final GameRules rules = new GameRules(GameType.Commander);
        rules.setGamesPerMatch(1);
        rules.addAppliedVariant(GameType.Commander);
        rules.setAISideboardingEnabled(false);
        rules.setSideboardForAI(false);
        rules.setPlayForAnte(false);

        final Match match = new Match(rules, players, "Goldforge Headless Commander");
        final Game game = match.createGame();

        final long gameStartNanos = System.nanoTime();
        match.startGame(game);
        final long playDurationMs = (System.nanoTime() - gameStartNanos) / 1_000_000L;

        if (!game.isGameOver()) {
            throw new IllegalStateException("Forge game returned without reaching a terminal game-over state");
        }
        final GameOutcome outcome = game.getOutcome() != null ? game.getOutcome() : match.getLastOutcome();
        if (outcome == null) {
            throw new IllegalStateException("Forge game ended without a structured GameOutcome");
        }

        final boolean draw = outcome.isDraw();
        final GameEndReason reason = outcome.getWinCondition();
        final String winCondition = reason == null ? null : reason.name();
        Integer winnerIndex = null;
        String winnerName = null;
        if (!draw) {
            final RegisteredPlayer winning = outcome.getWinningPlayer();
            final LobbyPlayer winningLobby = outcome.getWinningLobbyPlayer();
            if (winning == null && winningLobby == null) {
                throw new IllegalStateException("Forge game is not a draw but has no identifiable winner");
            }
            winnerIndex = mapWinnerIndex(players, winning, winningLobby);
            final LobbyPlayer seatLobby = players.get(winnerIndex - 1).getPlayer();
            winnerName = seatLobby != null ? seatLobby.getName()
                    : winningLobby != null ? winningLobby.getName() : null;
        }

        final List<String> playerOutcomes = new ArrayList<>(outcome.getOutcomeStrings());
        return new GameRunReport(draw ? "DRAW" : "WIN", winnerIndex, winnerName, draw,
                winCondition, outcome.getLastTurnNumber(), outcome.getLifeDelta(),
                players.get(0).getStartingLife(), playerOutcomes, playDurationMs);
    }

    static int mapWinnerIndex(final List<RegisteredPlayer> players, final RegisteredPlayer winning,
                              final LobbyPlayer winningLobby) {
        if (winning != null) {
            final int index = players.indexOf(winning);
            if (index >= 0) {
                return index + 1;
            }
        }
        if (winningLobby != null) {
            for (int i = 0; i < players.size(); i++) {
                if (winningLobby.equals(players.get(i).getPlayer())) {
                    return i + 1;
                }
            }
        }
        throw new IllegalStateException("Forge game winner could not be mapped to a player index");
    }

    private static String playerName(final int index, final Deck deck) {
        final String deckName = deck.getName();
        return "Ai(" + index + ")-" + (deckName == null || deckName.isBlank() ? "deck" : deckName);
    }
}
