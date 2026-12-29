package goldforge.worker;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;

import org.testng.annotations.Test;

/**
 * End-to-end four-player Commander execution test using the M0.5.2 benchmark fixtures.
 */
public class FourPlayerGameExecutionTest {
    private static final String JOB_ID = "goldforge-four-player-e2e";
    private static final String SHA1 =
            "03412144b6f363f83873aa012e3ac77e5ecea84c45d944b497190362195b8903";
    private static final String SHA2 =
            "a7553f18cf544a6440d67ce8698d9283566463533b33f838a4ce8d5d60b1821b";
    private static final String SHA3 =
            "a9f79c6ad83febb330dacfa3f7b9d839cb3403615e406365fb47f4fd486a6c98";
    private static final String SHA4 =
            "5e7ed7f8587387d2765915bc5b490d660b8c49fe9d8be83c2a744d29975f238f";
    private static final List<String> NAMES = List.of(
            "Abzan Armor [TDC] [2025]",
            "Adaptive Enchantment [C18] [2018]",
            "Ahoy Mateys [LCC] [2023]",
            "Animated Army [BLC] [2024]");
    private static WorkerResult fourPlayerRun;

    private static synchronized WorkerResult fourPlayerRun() {
        if (fourPlayerRun == null) {
            final HeadlessWorker worker = TestFixtures.workerWithSharedContext(new ForgeGameRunner());
            fourPlayerRun = worker.execute(TestFixtures.validFourPlayerRequest(JOB_ID));
        }
        return fourPlayerRun;
    }

    @Test
    public void runsCompleteFourPlayerCommanderGameWithStructuredResult() throws IOException {
        final WorkerResult result = fourPlayerRun();
        assertTrue(result.completed(), "expected completed four-player game: " + result.toJson());
        assertEquals(result.status(), WorkerStatus.COMPLETED);
        assertEquals(result.exitCode(), 0);
        assertEquals(result.jobId(), JOB_ID);
        assertEquals(result.seed(), TestFixtures.FOUR_PLAYER_SEED);
        assertEquals(result.gameType(), "Commander");
        assertEquals(result.playerCount(), 4);
        assertEquals(result.mulligan(), "London");
        assertEquals(result.timeoutMs().longValue(), 300_000L);
        assertEquals(result.profiles(), List.of("Default", "Default", "Default", "Default"));
        assertNotNull(result.engineRevision());
        assertFalse(result.engineRevision().isBlank());
        assertNotNull(result.engineVersion());
        assertNull(result.error());
        assertEquals(result.terminationReason(), "AllOpponentsLost");
        assertTrue(result.durationMs() >= 0L);

        assertEquals(result.decks().size(), 4);
        assertEquals(result.deck1().name(), NAMES.get(0));
        assertEquals(result.deck2().name(), NAMES.get(1));
        assertEquals(result.deck3().name(), NAMES.get(2));
        assertEquals(result.deck4().name(), NAMES.get(3));
        assertEquals(result.deck1().sha256(), SHA1);
        assertEquals(result.deck2().sha256(), SHA2);
        assertEquals(result.deck3().sha256(), SHA3);
        assertEquals(result.deck4().sha256(), SHA4);
        assertEquals(result.deck1().sha256(), sha256(TestFixtures.FOUR_DECK1));
        assertEquals(result.deck2().sha256(), sha256(TestFixtures.FOUR_DECK2));
        assertEquals(result.deck3().sha256(), sha256(TestFixtures.FOUR_DECK3));
        assertEquals(result.deck4().sha256(), sha256(TestFixtures.FOUR_DECK4));
        for (final DeckSummary deck : result.decks()) {
            assertEquals(deck.mainCardCount().intValue(), 99);
            assertEquals(deck.sideboardCardCount().intValue(), 0);
            assertNotNull(deck.commanders());
            assertEquals(deck.commanders().size(), 1);
        }
        assertEquals(result.deck1().commanders(), List.of("Felothar the Steadfast"));
        assertEquals(result.deck2().commanders(), List.of("Estrid, the Masked"));
        assertEquals(result.deck3().commanders(), List.of("Admiral Brass, Unsinkable"));
        assertEquals(result.deck4().commanders(), List.of("Bello, Bard of the Brambles"));

        assertNotNull(result.resources());
        assertTrue(result.resources().ok());
        assertEquals(result.resources().missingRequired(), List.of());
        assertEquals(result.resources().missingOptional(), List.of());
        assertNotNull(result.bootstrap());
        assertTrue(result.bootstrap().durationMs() >= 0L);
        assertTrue(result.bootstrap().availableProfiles().containsAll(
                List.of("Cautious", "Default", "Experimental", "Hard", "Hardest", "Reckless")));
        assertEquals(result.bootstrap().warnings(), List.of());

        final GameRunReport game = result.game();
        assertNotNull(game);
        assertEquals(game.classification(), "WIN");
        assertFalse(game.draw());
        assertEquals(game.winCondition(), "AllOpponentsLost");
        assertNotNull(game.winnerIndex());
        final int winnerIndex = game.winnerIndex();
        assertTrue(winnerIndex >= 1 && winnerIndex <= 4,
                "winner index must map to a four-player seat: " + winnerIndex);
        final String expectedWinner = "Ai(" + winnerIndex + ")-" + NAMES.get(winnerIndex - 1);
        assertEquals(game.winnerName(), expectedWinner);
        assertTrue(game.turnCount() > 0, "expected a positive terminal turn count: " + game.turnCount());
        assertEquals(game.startingLife(), 40);
        assertTrue(game.lifeDelta() >= 0);
        assertNotNull(game.playerOutcomes());
        assertEquals(game.playerOutcomes().size(), 4);
        final String joinedOutcomes = String.join("\n", game.playerOutcomes());
        for (final String name : NAMES) {
            assertTrue(joinedOutcomes.contains(name), "missing outcome for " + name + ": " + joinedOutcomes);
        }
        assertEquals(game.playerOutcomes().stream().filter(line -> line.contains("has won")).count(), 1L);
        assertEquals(game.playerOutcomes().stream().filter(line -> line.contains("has lost")).count(), 3L);
        assertTrue(game.playDurationMs() >= 0L);

        final String json = result.toJson();
        assertTrue(json.startsWith("{"), json);
        assertTrue(json.contains("\"schema\":\"goldforge.worker.result.v1\""), json);
        assertTrue(json.contains("\"status\":\"COMPLETED\""), json);
        assertTrue(json.contains("\"completed\":true"), json);
        assertTrue(json.contains("\"exit_code\":0"), json);
        assertTrue(json.contains("\"player_count\":4"), json);
        assertTrue(json.contains("\"deck3\":{"), json);
        assertTrue(json.contains("\"deck4\":{"), json);
        assertTrue(json.contains("\"player3\":\"Default\""), json);
        assertTrue(json.contains("\"player4\":\"Default\""), json);
        assertTrue(json.contains("\"winner\":{\"player_index\":" + winnerIndex
                + ",\"player_name\":\"" + expectedWinner + "\"}"), json);
        assertTrue(json.contains("\"starting_life\":40"), json);
        assertTrue(json.contains("\"error\":null"), json);
        System.out.println("GOLDFORGE_FOUR_PLAYER_RESULT=" + json);
    }

    private static String sha256(final Path path) throws IOException {
        final byte[] raw = Files.readAllBytes(path);
        try {
            final byte[] hash = MessageDigest.getInstance("SHA-256").digest(raw);
            final StringBuilder hex = new StringBuilder(hash.length * 2);
            for (final byte b : hash) {
                hex.append(Character.forDigit((b >>> 4) & 0xF, 16));
                hex.append(Character.forDigit(b & 0xF, 16));
            }
            return hex.toString();
        } catch (final NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
