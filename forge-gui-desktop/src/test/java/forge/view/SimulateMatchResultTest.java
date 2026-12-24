package forge.view;

import static org.testng.AssertJUnit.assertEquals;
import static org.testng.AssertJUnit.assertFalse;
import static org.testng.AssertJUnit.assertNotNull;
import static org.testng.AssertJUnit.assertNull;
import static org.testng.AssertJUnit.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;

import org.mockito.Mockito;
import org.testng.annotations.Test;

import forge.ai.AITest;
import forge.ai.LobbyPlayerAi;
import forge.deck.Deck;
import forge.game.Game;
import forge.game.GameEndReason;
import forge.game.GameOutcome;
import forge.game.GameRules;
import forge.game.GameType;
import forge.game.Match;
import forge.game.player.GameLossReason;
import forge.game.player.Player;
import forge.game.player.RegisteredPlayer;
import forge.view.SimulateMatch.SimulationStatus;

/**
 * Regression tests for the headless simulation result classification and exit statuses.
 *
 * <p>Timeouts used to be recorded as a draw by calling {@code setGameOver(Draw)}, but
 * {@code Player.onGameOver()} then marked every player without an outcome as a winner. The runner
 * must classify a timeout as a draw, never as a player victory, and must propagate execution
 * failures to the process exit code without confusing them with completed games.
 */
public class SimulateMatchResultTest extends AITest {
    private static final int NO_WAIT_SECONDS = 1;

    private static Match matchReturning(final Game game) {
        final Match match = Mockito.mock(Match.class);
        Mockito.when(match.createGame()).thenReturn(game);
        Mockito.when(match.getRules()).thenReturn(game.getRules());
        return match;
    }

    private static SimulationStatus runWithRunner(final Match match, final SimulateMatch.GameRunner runner) {
        return SimulateMatch.simulateSingleMatchStatus(match, 0, false, runner);
    }

    @Test
    public void normalVictoryKeepsWinnerAndSuccessStatus() {
        final Game game = initAndCreateGame();
        final Player winner = game.getPlayers().get(0);
        final Player loser = game.getPlayers().get(1);
        loser.concede();
        game.getAction().checkGameOverCondition();

        assertTrue("precondition: the game should be over", game.isGameOver());
        final GameOutcome outcome = game.getOutcome();
        assertNotNull("precondition: a completed game must have an outcome", outcome);
        assertFalse("a normal victory is not a draw", outcome.isDraw());
        assertEquals("precondition: the non-conceding player wins",
                winner.getName(), outcome.getWinningLobbyPlayer().getName());
        assertTrue(outcome.isWinner(winner.getRegisteredPlayer()));
        assertFalse(outcome.isWinner(loser.getRegisteredPlayer()));

        final SimulationStatus status = runWithRunner(matchReturning(game),
                (match, g, timeoutSeconds, onGameFinished) -> onGameFinished.run());

        assertEquals("a normal completed game must stay a win", SimulationStatus.WIN, status);
        assertEquals("a normal completed game exits successfully",
                SimulateMatch.EXIT_SUCCESS, SimulateMatch.exitCodeFor(status));
        assertEquals("the completed game's winner is unchanged",
                winner.getName(), game.getOutcome().getWinningLobbyPlayer().getName());
    }

    @Test
    public void ordinaryCompletedDrawKeepsDrawStatusAndLossReasons() {
        final Game game = initAndCreateGame();
        for (final Player player : game.getPlayers()) {
            assertTrue("precondition: both players can lose", player.loseConditionMet(GameLossReason.LifeReachedZero, null));
        }
        game.getAction().checkGameOverCondition();

        assertTrue("precondition: the game should be over", game.isGameOver());
        final GameOutcome outcome = game.getOutcome();
        assertNotNull(outcome);
        assertEquals(GameEndReason.Draw, outcome.getWinCondition());
        assertTrue(outcome.isDraw());
        assertNull("a draw has no winning lobby player", outcome.getWinningLobbyPlayer());
        assertNull("a draw has no winning player", outcome.getWinningPlayer());
        for (final Player player : game.getRegisteredPlayers()) {
            assertNotNull(player.getOutcome());
            assertFalse("no player wins a completed draw", player.getOutcome().hasWon());
            assertEquals("an ordinary draw preserves the recorded loss reason",
                    GameLossReason.LifeReachedZero, player.getOutcome().lossState);
            assertFalse(outcome.isWinner(player.getRegisteredPlayer()));
        }

        final SimulationStatus status = runWithRunner(matchReturning(game),
                (match, g, timeoutSeconds, onGameFinished) -> onGameFinished.run());

        assertEquals("a completed draw is classified as a draw", SimulationStatus.DRAW, status);
        assertEquals("a completed draw exits successfully",
                SimulateMatch.EXIT_SUCCESS, SimulateMatch.exitCodeFor(status));
        assertEquals("an ordinary draw is not reclassified as a timeout draw",
                GameLossReason.LifeReachedZero,
                game.getRegisteredPlayers().get(0).getOutcome().lossState);
    }

    @Test
    public void timeoutDrawIsNeverReportedAsVictory() {
        final List<RegisteredPlayer> players = new ArrayList<>();
        players.add(new RegisteredPlayer(new Deck()).setPlayer(new LobbyPlayerAi("Ai(1)", null)));
        players.add(new RegisteredPlayer(new Deck()).setPlayer(new LobbyPlayerAi("Ai(2)", null)));
        final GameRules rules = new GameRules(GameType.Constructed);
        rules.setSimTimeout(NO_WAIT_SECONDS);
        final Match match = new Match(rules, players, "Test");
        final AtomicReference<Game> played = new AtomicReference<>();

        final SimulationStatus status = runWithRunner(match, (mc, game, timeoutSeconds, onGameFinished) -> {
            played.set(game);
            throw new TimeoutException("simulated timeout");
        });

        assertEquals("a timeout is a valid timeout draw", SimulationStatus.TIMEOUT_DRAW, status);
        assertEquals("a timeout draw exits successfully",
                SimulateMatch.EXIT_SUCCESS, SimulateMatch.exitCodeFor(status));

        final Game game = played.get();
        assertNotNull("the runner should have created a game", game);
        assertTrue("a timed-out game must be marked game over", game.isGameOver());
        final GameOutcome outcome = game.getOutcome();
        assertNotNull(outcome);
        assertEquals(GameEndReason.Draw, outcome.getWinCondition());
        assertTrue("the timeout outcome must be a draw", outcome.isDraw());
        assertNull("a timeout draw has no winning lobby player", outcome.getWinningLobbyPlayer());
        assertNull("a timeout draw has no winning player", outcome.getWinningPlayer());
        for (final Player player : game.getRegisteredPlayers()) {
            assertNotNull("a timeout draw records an outcome for every player", player.getOutcome());
            assertFalse("a timeout draw must not mark any player as a winner", player.getOutcome().hasWon());
            assertEquals(GameLossReason.IntentionalDraw, player.getOutcome().lossState);
            assertFalse(outcome.isWinner(player.getRegisteredPlayer()));
        }
    }

    @Test
    public void timeoutRaceWithCompletedVictoryFailsInsteadOfReportingWin() {
        final Game game = initAndCreateGame();
        game.getPlayers().get(1).concede();
        game.getAction().checkGameOverCondition();
        assertFalse("precondition: the game is already won", game.getOutcome().isDraw());

        final SimulationStatus status = runWithRunner(matchReturning(game),
                (match, g, timeoutSeconds, onGameFinished) -> {
                    throw new TimeoutException("simulated timeout after game over");
                });

        assertEquals("a timeout whose game is not a draw must not be reported as a win",
                SimulationStatus.FAILURE, status);
        assertEquals(SimulateMatch.EXIT_EXECUTION_FAILURE, SimulateMatch.exitCodeFor(status));
        assertFalse("the pre-existing win outcome may not be rewritten into a draw",
                game.getOutcome().isDraw());
    }

    @Test
    public void unrecoverableExecutionFailureReturnsFailureExitCode() {
        final Game game = initAndCreateGame();
        final SimulationStatus status = runWithRunner(matchReturning(game),
                (match, g, timeoutSeconds, onGameFinished) -> {
                    throw new IllegalStateException("simulated execution failure");
                });

        assertEquals("an exception during execution is a failure", SimulationStatus.FAILURE, status);
        assertEquals("an execution failure must return a non-zero exit code",
                SimulateMatch.EXIT_EXECUTION_FAILURE, SimulateMatch.exitCodeFor(status));
        assertTrue("the failure path still finalizes the game to avoid leaking it",
                game.isGameOver());
        assertTrue("the finalized fallback outcome is a draw",
                game.getOutcome().isDraw());
    }

    @Test
    public void gameCreationFailureReturnsFailureExitCode() {
        final Match match = Mockito.mock(Match.class);
        Mockito.when(match.createGame()).thenThrow(new IllegalStateException("simulated creation failure"));
        final SimulationStatus status = runWithRunner(match,
                (mc, game, timeoutSeconds, onGameFinished) -> {
                    throw new AssertionError("runner must not be called when game creation fails");
                });

        assertEquals("a game creation exception is a failure", SimulationStatus.FAILURE, status);
        assertEquals(SimulateMatch.EXIT_EXECUTION_FAILURE, SimulateMatch.exitCodeFor(status));
    }

    @Test
    public void invalidInputExitCodeIsNonZeroAndDistinctFromExecutionFailure() {
        assertTrue("invalid input must be non-zero", SimulateMatch.EXIT_INVALID_INPUT != 0);
        assertTrue("invalid input and execution failure should be distinguishable",
                SimulateMatch.EXIT_INVALID_INPUT != SimulateMatch.EXIT_EXECUTION_FAILURE);
        assertEquals(SimulateMatch.EXIT_SUCCESS,
                SimulateMatch.exitCodeFor(SimulationStatus.WIN));
        assertEquals(SimulateMatch.EXIT_SUCCESS,
                SimulateMatch.exitCodeFor(SimulationStatus.DRAW));
        assertEquals(SimulateMatch.EXIT_SUCCESS,
                SimulateMatch.exitCodeFor(SimulationStatus.TIMEOUT_DRAW));
        assertEquals(SimulateMatch.EXIT_EXECUTION_FAILURE,
                SimulateMatch.exitCodeFor(SimulationStatus.FAILURE));
    }
}
