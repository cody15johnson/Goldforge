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
 * Runs a genuine two-player, AI-vs-AI Commander game through Forge's normal game loop.
 */
final class ForgeGameRunner implements GameRunner {
    @Override
    public GameRunReport run(final BootstrapContext context, final GameRunInput input) {
        final WorkerRequest request = input.request();
        final Deck deck1 = input.deck1();
        final Deck deck2 = input.deck2();

        final String name1 = playerName(1, deck1);
        final String name2 = playerName(2, deck2);

        final LobbyPlayerAi lobby1 = new LobbyPlayerAi(name1, Collections.emptySet());
        lobby1.setAiProfile(request.profile1());
        lobby1.setRotateProfileEachGame(false);

        final LobbyPlayerAi lobby2 = new LobbyPlayerAi(name2, Collections.emptySet());
        lobby2.setAiProfile(request.profile2());
        lobby2.setRotateProfileEachGame(false);

        final RegisteredPlayer player1 = RegisteredPlayer.forCommander(deck1).setPlayer(lobby1);
        final RegisteredPlayer player2 = RegisteredPlayer.forCommander(deck2).setPlayer(lobby2);
        if (player1.getStartingLife() != 40 || player2.getStartingLife() != 40) {
            throw new IllegalStateException("Commander players must start at 40 life, got "
                    + player1.getStartingLife() + " and " + player2.getStartingLife());
        }
        final List<RegisteredPlayer> players = List.of(player1, player2);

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
            if (winning != null) {
                final int index = players.indexOf(winning);
                if (index >= 0) {
                    winnerIndex = index + 1;
                }
                final LobbyPlayer lobbyPlayer = winning.getPlayer();
                winnerName = lobbyPlayer != null ? lobbyPlayer.getName() : null;
            }
            if (winnerIndex == null) {
                final LobbyPlayer winningLobby = outcome.getWinningLobbyPlayer();
                if (winningLobby == null) {
                    throw new IllegalStateException("Forge game is not a draw but has no identifiable winner");
                }
                winnerName = winningLobby.getName();
                for (int i = 0; i < players.size(); i++) {
                    if (winningLobby.equals(players.get(i).getPlayer())) {
                        winnerIndex = i + 1;
                        break;
                    }
                }
            }
            if (winnerIndex == null) {
                throw new IllegalStateException("Forge game winner could not be mapped to a player index");
            }
        }

        final List<String> playerOutcomes = new ArrayList<>(outcome.getOutcomeStrings());
        return new GameRunReport(draw ? "DRAW" : "WIN", winnerIndex, winnerName, draw,
                winCondition, outcome.getLastTurnNumber(), outcome.getLifeDelta(),
                player1.getStartingLife(), playerOutcomes, playDurationMs);
    }

    private static String playerName(final int index, final Deck deck) {
        final String deckName = deck.getName();
        return "Ai(" + index + ")-" + (deckName == null || deckName.isBlank() ? "deck" : deckName);
    }
}
