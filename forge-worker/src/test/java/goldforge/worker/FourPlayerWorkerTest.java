package goldforge.worker;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.fail;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import org.testng.annotations.Test;

import forge.LobbyPlayer;
import forge.ai.LobbyPlayerAi;
import forge.deck.Deck;
import forge.game.player.RegisteredPlayer;

/**
 * Tests for additive two- or four-player worker requests, validation, and result classification.
 */
public class FourPlayerWorkerTest {
    private static final List<String> FOUR_NAMES = List.of(
            "Ai(1)-Abzan Armor [TDC] [2025]",
            "Ai(2)-Adaptive Enchantment [C18] [2018]",
            "Ai(3)-Ahoy Mateys [LCC] [2023]",
            "Ai(4)-Animated Army [BLC] [2024]");

    @Test
    public void parsesValidFourPlayerRequestInSeatOrder() {
        final String[] args = {
                "--job-id", "four-player-parse",
                "--resources", TestFixtures.RESOURCES_ROOT.toString(),
                "--deck1", TestFixtures.FOUR_DECK1.toString(),
                "--profile1", "Default",
                "--deck2=" + TestFixtures.FOUR_DECK2,
                "--profile2", "Cautious",
                "--deck3", TestFixtures.FOUR_DECK3.toString(),
                "--profile3=Hard",
                "--deck4", TestFixtures.FOUR_DECK4.toString(),
                "--profile4", "Reckless",
                "--seed", "2001"
        };
        final RequestParser.Parsed parsed = RequestParser.parse(args);
        final WorkerRequest request = parsed.request();

        assertEquals(request.playerCount(), 4);
        assertEquals(request.decks(), List.of(
                TestFixtures.FOUR_DECK1.toAbsolutePath().normalize(),
                TestFixtures.FOUR_DECK2.toAbsolutePath().normalize(),
                TestFixtures.FOUR_DECK3.toAbsolutePath().normalize(),
                TestFixtures.FOUR_DECK4.toAbsolutePath().normalize()));
        assertEquals(request.profiles(), List.of("Default", "Cautious", "Hard", "Reckless"));
        assertEquals(request.deck3(), TestFixtures.FOUR_DECK3.toAbsolutePath().normalize());
        assertEquals(request.deck4(), TestFixtures.FOUR_DECK4.toAbsolutePath().normalize());
        assertEquals(request.profile3(), "Hard");
        assertEquals(request.profile4(), "Reckless");
        assertEquals(request.seed(), 2001L);
        assertEquals(request.mulligan(), "London");
    }

    @Test
    public void validTwoAndFourPlayerWorkerRequestsNormalizeSeats() {
        final WorkerRequest two = TestFixtures.validRequest("two-seat-request");
        assertEquals(two.playerCount(), 2);
        assertEquals(two.decks().size(), 2);
        assertEquals(two.profiles(), List.of("Default", "Hard"));
        assertNull(two.deck3());
        assertNull(two.deck4());
        assertNull(two.profile3());
        assertNull(two.profile4());

        final WorkerRequest four = TestFixtures.validFourPlayerRequest("four-seat-request");
        assertEquals(four.playerCount(), 4);
        assertEquals(four.decks().size(), 4);
        assertEquals(four.profiles(), List.of("Default", "Default", "Default", "Default"));
        assertEquals(four.deck3(), TestFixtures.FOUR_DECK3.toAbsolutePath().normalize());
        assertEquals(four.deck4(), TestFixtures.FOUR_DECK4.toAbsolutePath().normalize());
    }

    @Test
    public void workerRequestRejectsPartialThirdAndFourthSeats() {
        final Path resources = TestFixtures.RESOURCES_ROOT;
        final Path d1 = TestFixtures.DECK1;
        final Path d2 = TestFixtures.DECK2;
        final Path d3 = TestFixtures.FOUR_DECK3;
        final Path d4 = TestFixtures.FOUR_DECK4;
        assertInvalidRequest(() -> new WorkerRequest("p3-deck-only", resources, d1, d2, d3, null,
                "Default", "Hard", null, null, 1L, 1000L, "London"));
        assertInvalidRequest(() -> new WorkerRequest("p3-profile-only", resources, d1, d2, null, null,
                "Default", "Hard", "Default", null, 1L, 1000L, "London"));
        assertInvalidRequest(() -> new WorkerRequest("three-players", resources, d1, d2, d3, null,
                "Default", "Hard", "Default", null, 1L, 1000L, "London"));
        assertInvalidRequest(() -> new WorkerRequest("p4-without-p3", resources, d1, d2, null, d4,
                "Default", "Hard", null, "Default", 1L, 1000L, "London"));
        assertInvalidRequest(() -> new WorkerRequest("missing-profile4", resources, d1, d2, d3, d4,
                "Default", "Hard", "Default", null, 1L, 1000L, "London"));
        assertInvalidRequest(() -> new WorkerRequest("blank-profile3", resources, d1, d2, d3, d4,
                "Default", "Hard", " ", "Default", 1L, 1000L, "London"));
    }

    private static void assertInvalidRequest(final Runnable action) {
        try {
            action.run();
            fail("expected invalid-argument");
        } catch (final InvalidInputException e) {
            assertEquals(e.category(), "invalid-argument");
        }
    }

    @Test
    public void cliRejectsThreePlayerRequestBeforeBootstrapOrGame() {
        assertCliRejected(withArgs(baseFourPlayerArgs("three-player-cli"),
                        "--deck3", TestFixtures.FOUR_DECK3.toString(),
                        "--profile3", "Default"),
                "missing-argument", "--deck4", "--profile4");
    }

    @Test
    public void cliRejectsIncompleteThirdPlayerConfiguration() {
        assertCliRejected(withArgs(baseFourPlayerArgs("missing-profile3"),
                        "--deck3", TestFixtures.FOUR_DECK3.toString()),
                "missing-argument", "--profile3", "--deck4", "--profile4");
        assertCliRejected(withArgs(baseFourPlayerArgs("missing-deck3"),
                        "--profile3", "Default"),
                "missing-argument", "--deck3", "--deck4", "--profile4");
    }

    @Test
    public void cliRejectsIncompleteFourthPlayerConfiguration() {
        assertCliRejected(withArgs(baseFourPlayerArgs("missing-profile4"),
                        "--deck3", TestFixtures.FOUR_DECK3.toString(),
                        "--profile3", "Default",
                        "--deck4", TestFixtures.FOUR_DECK4.toString()),
                "missing-argument", "--profile4");
        assertCliRejected(withArgs(baseFourPlayerArgs("missing-deck4"),
                        "--deck3", TestFixtures.FOUR_DECK3.toString(),
                        "--profile3", "Default",
                        "--profile4", "Default"),
                "missing-argument", "--deck4");
    }

    @Test
    public void cliRejectsFourthPlayerWithoutThirdPlayer() {
        assertCliRejected(withArgs(baseFourPlayerArgs("fourth-without-third"),
                        "--deck4", TestFixtures.FOUR_DECK4.toString(),
                        "--profile4", "Default"),
                "missing-argument", "--deck3", "--profile3");
        assertCliRejected(withArgs(baseFourPlayerArgs("profile4-without-third"),
                        "--profile4", "Default"),
                "missing-argument", "--deck3", "--profile3", "--deck4");
    }

    @Test
    public void cliRejectsUnknownFourthSeatOptionsAndMissingRequiredArguments() {
        assertCliRejected(withArgs(baseFourPlayerArgs("unknown-deck5"), "--deck5", "x.dck"),
                "unknown-option", "--deck5");
        assertCliRejected(withArgs(baseFourPlayerArgs("unknown-profile5"), "--profile5", "Default"),
                "unknown-option", "--profile5");
        assertCliRejected(new String[] {"--deck1", "a.dck", "--profile1", "Default"},
                "missing-argument", "--job-id");
    }

    private static void assertCliRejected(final String[] args, final String expectedCategory,
                                          final String... messageParts) {
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        final ByteArrayOutputStream err = new ByteArrayOutputStream();
        final int exit = GoldforgeWorkerCli.run(args,
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8),
                TestFixtures.workerWithoutBootstrap());

        assertEquals(exit, 2);
        assertEquals(err.size(), 0);
        final String stdout = out.toString(StandardCharsets.UTF_8).trim();
        assertEquals(stdout.lines().count(), 1L, stdout);
        assertTrue(stdout.contains("\"status\":\"INVALID_INPUT\""), stdout);
        assertTrue(stdout.contains("\"completed\":false"), stdout);
        assertTrue(stdout.contains("\"exit_code\":2"), stdout);
        assertTrue(stdout.contains("\"category\":\"" + expectedCategory + "\""), stdout);
        assertTrue(stdout.contains("\"game\":null"), stdout);
        for (final String part : messageParts) {
            assertTrue(stdout.contains(part), "expected '" + part + "' in " + stdout);
        }
    }

    @Test
    public void cliRejectsDuplicateFourPlayerValueOptions() {
        assertCliRejected(withArgs(baseFourPlayerArgs("duplicate-deck3"),
                        "--deck3", TestFixtures.FOUR_DECK3.toString(),
                        "--deck3", TestFixtures.FOUR_DECK3.toString()),
                "invalid-argument", "duplicate option: --deck3", "\"player_count\":4",
                "\"player3\":null", "\"player4\":null", "\"deck3\":null", "\"deck4\":null");
        assertCliRejected(withArgs(baseFourPlayerArgs("duplicate-profile4"),
                        "--deck3", TestFixtures.FOUR_DECK3.toString(),
                        "--profile3", "Default",
                        "--deck4", TestFixtures.FOUR_DECK4.toString(),
                        "--profile4", "Default",
                        "--profile4", "Hard"),
                "invalid-argument", "duplicate option: --profile4", "\"player_count\":4");
    }

    @Test
    public void malformedFourPlayerCliInputReportsFourPlayerMetadata() {
        assertCliRejected(withArgs(baseFourPlayerArgs("incomplete-four-player"),
                        "--deck3", TestFixtures.FOUR_DECK3.toString()),
                "missing-argument", "\"player_count\":4", "\"player3\":null",
                "\"player4\":null", "\"deck3\":null", "\"deck4\":null");
        assertCliRejected(withArgs(baseFourPlayerArgs("invalid-timeout-four-player"),
                        "--deck3", TestFixtures.FOUR_DECK3.toString(),
                        "--profile3", "Default",
                        "--deck4", TestFixtures.FOUR_DECK4.toString(),
                        "--profile4", "Default",
                        "--timeout-ms", "0"),
                "invalid-argument", "\"player_count\":4");
    }

    @Test
    public void cliFourPlayerRequestEmitsFourSeatJson() {
        final AtomicInteger observedDecks = new AtomicInteger();
        final GameRunReport report = new GameRunReport("WIN", 3, FOUR_NAMES.get(2), false,
                "AllOpponentsLost", 17, 9, 40, fourOutcomes(3), 15L);
        final HeadlessWorker worker = TestFixtures.workerWithSharedContext((context, input) -> {
            observedDecks.set(input.decks().size());
            assertEquals(input.request().profiles(),
                    List.of("Default", "Default", "Default", "Default"));
            return report;
        });
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        final ByteArrayOutputStream err = new ByteArrayOutputStream();

        final int exit = GoldforgeWorkerCli.run(withArgs(baseFourPlayerArgs("cli-four-player"),
                        "--deck3", TestFixtures.FOUR_DECK3.toString(),
                        "--profile3", "Default",
                        "--deck4", TestFixtures.FOUR_DECK4.toString(),
                        "--profile4", "Default"),
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8), worker);

        assertEquals(exit, 0);
        assertEquals(err.size(), 0);
        assertEquals(observedDecks.get(), 4);
        final String stdout = out.toString(StandardCharsets.UTF_8).trim();
        assertEquals(stdout.lines().count(), 1L, stdout);
        assertTrue(stdout.contains("\"schema\":\"goldforge.worker.result.v1\""), stdout);
        assertTrue(stdout.contains("\"status\":\"COMPLETED\""), stdout);
        assertTrue(stdout.contains("\"player_count\":4"), stdout);
        assertTrue(stdout.contains("\"game_type\":\"Commander\""), stdout);
        assertTrue(stdout.contains(
                "\"ai_profiles\":{\"player1\":\"Default\",\"player2\":\"Default\","
                        + "\"player3\":\"Default\",\"player4\":\"Default\"}"), stdout);
        assertTrue(stdout.contains("\"deck3\":{"), stdout);
        assertTrue(stdout.contains("\"deck4\":{"), stdout);
        assertTrue(stdout.contains("Ahoy Mateys [LCC] [2023]"), stdout);
        assertTrue(stdout.contains("Animated Army [BLC] [2024]"), stdout);
        assertTrue(stdout.contains(
                "\"winner\":{\"player_index\":3,\"player_name\":\"Ai(3)-Ahoy Mateys [LCC] [2023]\"}"),
                stdout);
        assertTrue(stdout.contains("\"player_outcomes\":["), stdout);
        for (final String name : FOUR_NAMES) {
            assertTrue(stdout.contains(name), "expected outcome for " + name + " in " + stdout);
        }
    }

    @Test
    public void forgeWinnerMappingCoversAllFourSeatsAndLobbyFallback() {
        final List<RegisteredPlayer> seats = new ArrayList<>();
        final List<LobbyPlayer> lobbies = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            final LobbyPlayerAi lobby = new LobbyPlayerAi("Ai(" + i + ")-seat", Collections.emptySet());
            lobbies.add(lobby);
            seats.add(new RegisteredPlayer(new Deck("Seat " + i)).setPlayer(lobby));
        }
        for (int i = 0; i < seats.size(); i++) {
            assertEquals(ForgeGameRunner.mapWinnerIndex(seats, seats.get(i), null), i + 1,
                    "winning RegisteredPlayer must map to seat " + (i + 1));
            assertEquals(ForgeGameRunner.mapWinnerIndex(seats, null, lobbies.get(i)), i + 1,
                    "winning LobbyPlayer fallback must map to seat " + (i + 1));
        }
        try {
            ForgeGameRunner.mapWinnerIndex(seats, new RegisteredPlayer(new Deck("Unknown")), null);
            fail("unknown winner must be rejected");
        } catch (final IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("mapped"), expected.getMessage());
        }
    }

    @Test
    public void playerOneWinIsClassifiedForFourPlayers() {
        assertWinnerClassification(1);
    }

    @Test
    public void playerTwoWinIsClassifiedForFourPlayers() {
        assertWinnerClassification(2);
    }

    @Test
    public void playerThreeWinIsClassifiedForFourPlayers() {
        assertWinnerClassification(3);
    }

    @Test
    public void playerFourWinIsClassifiedForFourPlayers() {
        assertWinnerClassification(4);
    }

    private static void assertWinnerClassification(final int winnerIndex) {
        final String winnerName = FOUR_NAMES.get(winnerIndex - 1);
        final GameRunReport report = new GameRunReport("WIN", winnerIndex, winnerName, false,
                "AllOpponentsLost", 10 + winnerIndex, 5, 40, fourOutcomes(winnerIndex), 12L);
        final WorkerResult result = TestFixtures.workerWithSharedContext((context, input) -> report)
                .execute(TestFixtures.validFourPlayerRequest("four-player-win-" + winnerIndex));

        assertEquals(result.status(), WorkerStatus.COMPLETED);
        assertEquals(result.exitCode(), 0);
        assertTrue(result.completed());
        assertEquals(result.playerCount(), 4);
        assertEquals(result.terminationReason(), "AllOpponentsLost");
        assertEquals(result.profiles(), List.of("Default", "Default", "Default", "Default"));
        assertEquals(result.decks().size(), 4);
        assertNotNull(result.decks().get(2).sha256());
        assertNotNull(result.decks().get(3).sha256());
        assertNotNull(result.game());
        assertEquals(result.game().classification(), "WIN");
        assertFalse(result.game().draw());
        assertEquals(result.game().winnerIndex().intValue(), winnerIndex);
        assertEquals(result.game().winnerName(), winnerName);
        assertEquals(result.game().startingLife(), 40);
        assertEquals(result.game().playerOutcomes().size(), 4);

        final String json = result.toJson();
        assertTrue(json.contains("\"player_count\":4"), json);
        assertTrue(json.contains("\"winner\":{\"player_index\":" + winnerIndex
                + ",\"player_name\":\"" + winnerName + "\"}"), json);
        assertTrue(json.contains("\"deck3\":{"), json);
        assertTrue(json.contains("\"deck4\":{"), json);
    }

    @Test
    public void drawIsClassifiedForFourPlayers() {
        final List<String> outcomes = List.of(
                "Ai(1)-Abzan Armor [TDC] [2025] has drawn",
                "Ai(2)-Adaptive Enchantment [C18] [2018] has drawn",
                "Ai(3)-Ahoy Mateys [LCC] [2023] has drawn",
                "Ai(4)-Animated Army [BLC] [2024] has drawn");
        final GameRunReport report = new GameRunReport("DRAW", null, null, true, "Draw", 12, 0,
                40, outcomes, 3L);
        final WorkerResult result = TestFixtures.workerWithSharedContext((context, input) -> report)
                .execute(TestFixtures.validFourPlayerRequest("four-player-draw"));

        assertEquals(result.status(), WorkerStatus.COMPLETED);
        assertEquals(result.exitCode(), 0);
        assertTrue(result.completed());
        assertEquals(result.terminationReason(), "Draw");
        assertEquals(result.playerCount(), 4);
        assertNotNull(result.game());
        assertEquals(result.game().classification(), "DRAW");
        assertTrue(result.game().draw());
        assertNull(result.game().winnerIndex());
        assertNull(result.game().winnerName());
        final String json = result.toJson();
        assertTrue(json.contains("\"classification\":\"DRAW\""), json);
        assertTrue(json.contains("\"draw\":true"), json);
        assertTrue(json.contains("\"winner\":null"), json);
        assertTrue(json.contains("\"player_count\":4"), json);
    }

    @Test
    public void timeoutIsClassifiedForFourPlayersBeforeCompletion() throws Exception {
        final CountDownLatch entered = new CountDownLatch(1);
        final GameRunner blockingRunner = (context, input) -> {
            entered.countDown();
            try {
                new CountDownLatch(1).await();
            } catch (final InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new CancellationException("interrupted after timeout");
            }
            throw new AssertionError("unreachable");
        };
        final WorkerRequest request = TestFixtures.request4("four-player-timeout",
                TestFixtures.FOUR_DECK1, TestFixtures.FOUR_DECK2, TestFixtures.FOUR_DECK3,
                TestFixtures.FOUR_DECK4, "Default", "Default", "Default", "Default",
                TestFixtures.FOUR_PLAYER_SEED, 3_000L, "London");
        final WorkerResult result = TestFixtures.workerWithSharedContext(blockingRunner).execute(request);

        assertEquals(result.status(), WorkerStatus.TIMEOUT);
        assertEquals(result.exitCode(), 5);
        assertFalse(result.completed());
        assertEquals(result.terminationReason(), "timeout");
        assertNotNull(result.error());
        assertEquals(result.error().category(), "timeout");
        assertTrue(result.error().message().contains("3000"), result.error().message());
        assertEquals(result.playerCount(), 4);
        assertEquals(result.decks().size(), 4);
        assertNotNull(result.deck3().sha256());
        assertNotNull(result.deck4().sha256());
        assertNull(result.game());
        assertEquals(entered.getCount(), 0L, "game runner should have been started before timeout");
        final String json = result.toJson();
        assertTrue(json.contains("\"status\":\"TIMEOUT\""), json);
        assertTrue(json.contains("\"completed\":false"), json);
        assertTrue(json.contains("\"exit_code\":5"), json);
        assertTrue(json.contains("\"game\":null"), json);
        assertTrue(json.contains("\"player_count\":4"), json);
    }

    @Test
    public void executionFailureIsClassifiedForFourPlayers() {
        final GameRunner failingRunner = (context, input) -> {
            assertEquals(input.decks().size(), 4);
            throw new IllegalStateException("synthetic four-player game failure");
        };
        final WorkerResult result = TestFixtures.workerWithSharedContext(failingRunner)
                .execute(TestFixtures.validFourPlayerRequest("four-player-execution-failure"));

        assertEquals(result.status(), WorkerStatus.EXECUTION_FAILURE);
        assertEquals(result.exitCode(), 4);
        assertFalse(result.completed());
        assertEquals(result.terminationReason(), "execution_failure");
        assertNotNull(result.error());
        assertEquals(result.error().category(), "game-execution-error");
        assertEquals(result.error().exception(), IllegalStateException.class.getName());
        assertTrue(result.error().message().contains("synthetic four-player game failure"),
                result.error().message());
        assertEquals(result.playerCount(), 4);
        assertNotNull(result.deck3().sha256());
        assertNotNull(result.deck4().sha256());
        assertNull(result.game());
        final String json = result.toJson();
        assertTrue(json.contains("\"status\":\"EXECUTION_FAILURE\""), json);
        assertTrue(json.contains("\"exit_code\":4"), json);
        assertTrue(json.contains("\"game\":null"), json);
        assertTrue(json.contains("\"player_count\":4"), json);
    }

    @Test
    public void missingFourthDeckIsRejectedBeforeBootstrap() {
        final Path missing = TestFixtures.repositoryRoot().resolve("no-such-fourth-deck.dck");
        final WorkerRequest request = TestFixtures.request4("missing-fourth-deck",
                TestFixtures.FOUR_DECK1, TestFixtures.FOUR_DECK2, TestFixtures.FOUR_DECK3, missing,
                "Default", "Default", "Default", "Default", TestFixtures.FOUR_PLAYER_SEED,
                60_000L, "London");
        final WorkerResult result = TestFixtures.workerWithoutBootstrap().execute(request);

        assertEquals(result.status(), WorkerStatus.INVALID_INPUT);
        assertEquals(result.exitCode(), 2);
        assertFalse(result.completed());
        assertNotNull(result.error());
        assertEquals(result.error().category(), "deck-missing");
        assertTrue(result.error().message().startsWith("player4 deck is missing"),
                result.error().message());
        assertNull(result.bootstrap());
        assertNull(result.game());
        assertEquals(result.decks().size(), 4);
        assertNotNull(result.deck1().sha256());
        assertNotNull(result.deck2().sha256());
        assertNotNull(result.deck3().sha256());
        assertNull(result.deck4().sha256());
        final String json = result.toJson();
        assertTrue(json.contains("\"player_count\":4"), json);
        assertTrue(json.contains("\"deck3\":{"), json);
        assertTrue(json.contains("\"deck4\":{"), json);
    }

    @Test
    public void unknownFourthPlayerProfileIsRejectedBeforeGame() {
        final WorkerRequest request = TestFixtures.request4("unknown-fourth-profile",
                TestFixtures.FOUR_DECK1, TestFixtures.FOUR_DECK2, TestFixtures.FOUR_DECK3,
                TestFixtures.FOUR_DECK4, "Default", "Default", "Default", "NoSuchProfile",
                TestFixtures.FOUR_PLAYER_SEED, 60_000L, "London");
        final WorkerResult result = TestFixtures.workerWithSharedContext((context, input) -> {
            throw new AssertionError("game must not run for unknown profile");
        }).execute(request);

        assertEquals(result.status(), WorkerStatus.INVALID_INPUT);
        assertEquals(result.exitCode(), 2);
        assertFalse(result.completed());
        assertNotNull(result.error());
        assertEquals(result.error().category(), "unknown-profile");
        assertTrue(result.error().message().contains("NoSuchProfile"), result.error().message());
        assertTrue(result.error().message().contains("player4"), result.error().message());
        assertNotNull(result.bootstrap());
        assertNotNull(result.deck4().sha256());
        assertNull(result.game());
    }

    @Test
    public void fourPlayerReuseOfSameWorkerIsRejected() {
        final AtomicInteger invocations = new AtomicInteger();
        final GameRunReport report = new GameRunReport("WIN", 1, FOUR_NAMES.get(0), false,
                "AllOpponentsLost", 8, 4, 40, fourOutcomes(1), 5L);
        final HeadlessWorker worker = TestFixtures.workerWithSharedContext((context, input) -> {
            invocations.incrementAndGet();
            return report;
        });

        final WorkerResult first = worker.execute(TestFixtures.validFourPlayerRequest("four-first"));
        final WorkerResult second = worker.execute(TestFixtures.validFourPlayerRequest("four-second"));

        assertTrue(first.completed(), first.toJson());
        assertEquals(second.status(), WorkerStatus.EXECUTION_FAILURE);
        assertEquals(second.exitCode(), 4);
        assertEquals(second.error().category(), "worker-reuse-rejected");
        assertEquals(second.playerCount(), 4);
        assertEquals(second.decks().size(), 4);
        assertNull(second.deck3().sha256());
        assertNull(second.deck4().sha256());
        assertNull(second.game());
        assertEquals(second.durationMs(), 0L);
        assertEquals(invocations.get(), 1, "rejected reuse must not invoke the runner");
        final String json = second.toJson();
        assertTrue(json.contains("\"player_count\":4"), json);
        assertTrue(json.contains("\"player3\":\"Default\""), json);
        assertTrue(json.contains("\"player4\":\"Default\""), json);
        assertTrue(json.contains("\"deck3\":{"), json);
        assertTrue(json.contains("\"deck4\":{"), json);
    }

    @Test
    @SuppressWarnings("unchecked")
    public void twoPlayerJsonRepresentationRemainsUnchanged() {
        final GameRunReport report = new GameRunReport("WIN", 1,
                "Ai(1)-Adaptive Enchantment [C18] [2018]", false, "AllOpponentsLost", 12, 7, 40,
                List.of("player 1 wins", "player 2 loses"), 5L);
        final WorkerResult result = TestFixtures.workerWithSharedContext((context, input) -> report)
                .execute(TestFixtures.validRequest("two-player-json-compat"));

        assertEquals(result.playerCount(), 2);
        assertEquals(result.profiles(), List.of("Default", "Hard"));
        assertEquals(result.decks().size(), 2);
        assertNull(result.deck3());
        assertNull(result.deck4());
        assertNull(result.profile3());
        assertNull(result.profile4());

        final Map<String, Object> json = result.toJsonMap();
        final Map<String, Object> profiles = (Map<String, Object>) json.get("ai_profiles");
        final Map<String, Object> decks = (Map<String, Object>) json.get("decks");
        assertEquals(List.copyOf(profiles.keySet()), List.of("player1", "player2"));
        assertEquals(List.copyOf(decks.keySet()), List.of("deck1", "deck2"));
        final String text = result.toJson();
        assertFalse(text.contains("\"player3\""), text);
        assertFalse(text.contains("\"player4\""), text);
        assertFalse(text.contains("\"deck3\""), text);
        assertFalse(text.contains("\"deck4\""), text);
        assertTrue(text.contains("\"player_count\":2"), text);
        assertTrue(text.contains("\"schema\":\"goldforge.worker.result.v1\""), text);
        assertTrue(text.contains("\"ai_profiles\":{\"player1\":\"Default\",\"player2\":\"Hard\"}"),
                text);
    }

    private static String[] baseFourPlayerArgs(final String jobId) {
        return new String[] {
                "--job-id", jobId,
                "--resources", TestFixtures.RESOURCES_ROOT.toString(),
                "--deck1", TestFixtures.FOUR_DECK1.toString(),
                "--profile1", "Default",
                "--deck2", TestFixtures.FOUR_DECK2.toString(),
                "--profile2", "Default",
                "--seed", Long.toString(TestFixtures.FOUR_PLAYER_SEED)
        };
    }

    private static String[] withArgs(final String[] base, final String... extra) {
        final String[] combined = new String[base.length + extra.length];
        System.arraycopy(base, 0, combined, 0, base.length);
        System.arraycopy(extra, 0, combined, base.length, extra.length);
        return combined;
    }

    private static List<String> fourOutcomes(final int winnerIndex) {
        final List<String> outcomes = new ArrayList<>(4);
        for (int i = 1; i <= 4; i++) {
            final String name = FOUR_NAMES.get(i - 1);
            outcomes.add(i == winnerIndex
                    ? name + " has won because all opponents have lost"
                    : name + " has lost because life total reached 0");
        }
        return outcomes;
    }
}
