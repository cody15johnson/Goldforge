package forge.view;

import static org.testng.AssertJUnit.assertEquals;
import static org.testng.AssertJUnit.assertNotNull;
import static org.testng.AssertJUnit.assertTrue;
import static org.testng.AssertJUnit.fail;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/**
 * Regressions for command-line option validation before the simulation runner indexes or parses
 * option values. Invalid input must produce a controlled diagnostic and exit status 2 instead of
 * an uncaught {@link IndexOutOfBoundsException} or {@link NumberFormatException}.
 */
public class SimulateMatchCliValidationTest {
    private static String[] withOption(final String option, final String... values) {
        final List<String> args = new ArrayList<>(Arrays.asList("sim", "-f", "Commander",
                "-d", "Deck One.dck", "Deck Two.dck", "-D", "decks", "-n", "2", "-c", "120",
                "-s", "42"));
        args.add(option);
        args.addAll(Arrays.asList(values));
        return args.toArray(new String[0]);
    }

    @DataProvider(name = "invalidArguments")
    public Object[][] invalidArguments() {
        return new Object[][] {
            {withOption("-n"), "Missing value for -n"},
            {withOption("-n", "abc"), "Invalid integer for -n: abc"},
            {withOption("-n", "0"), "Value for -n must be a positive integer: 0"},
            {withOption("-m"), "Missing value for -m"},
            {withOption("-m", "abc"), "Invalid integer for -m: abc"},
            {withOption("-m", "0"), "Value for -m must be a positive integer: 0"},
            {withOption("-c"), "Missing value for -c"},
            {withOption("-c", "abc"), "Invalid integer for -c: abc"},
            {withOption("-c", "0"), "Value for -c must be a positive integer: 0"},
            {withOption("-s"), "Missing value for -s"},
            {withOption("-s", "not-a-seed"), "Invalid seed for -s: not-a-seed"},
            {withOption("-f"), "Missing value for -f"},
            {withOption("-D"), "Missing value for -D"},
            {withOption("-p"), "Missing value for -p"},
            {withOption("-p", "abc"), "Invalid integer for -p: abc"},
            {withOption("-t"), "Missing value for -t"},
            {new String[] {"sim", "-f", "Commander", "-d", "-n", "1"},
                    "Missing value for -d"},
            {new String[] {"sim", "-f", "Commander", "-d", "Deck One.dck", "-a", "-n", "1"},
                    "Missing value for -a"},
            {new String[] {"sim", "-f", "Commander", "-q"},
                    "No decks supplied; use -d <deck> ..."},
        };
    }

    @Test(dataProvider = "invalidArguments")
    public void invalidOptionValueIsRejectedWithControlledDiagnostic(final String[] args,
                                                                       final String expectedMessage) {
        try {
            SimulateMatch.parseAndValidateArguments(args);
            fail("Expected invalid arguments to be rejected: " + String.join(" ", args));
        } catch (IllegalArgumentException e) {
            assertEquals(expectedMessage, e.getMessage());
        }
    }

    @Test
    public void validOptionsAreAcceptedIncludingTournamentStyleValues() {
        final Map<String, List<String>> params = SimulateMatch.parseAndValidateArguments(withOption("-mc", "max"));
        assertEquals("Commander", params.get("f").get(0));
        assertEquals("2", params.get("n").get(0));
        assertEquals("120", params.get("c").get(0));
        assertEquals("42", params.get("s").get(0));
        assertEquals(2, params.get("d").size());

        final Map<String, List<String>> matchParams = SimulateMatch.parseAndValidateArguments(new String[] {
                "sim", "-f", "commander", "-d", "Deck One.dck", "Deck Two.dck", "-D", "decks",
                "-m", "3", "-c", "5", "-s", "9001", "-a", "Default"});
        assertNotNull(matchParams);
        assertEquals("commander", matchParams.get("f").get(0));
        assertEquals("3", matchParams.get("m").get(0));
        assertEquals("9001", matchParams.get("s").get(0));

        final Map<String, List<String>> tournamentParams = SimulateMatch.parseAndValidateArguments(new String[] {
                "sim", "-f", "Commander", "-d", "Deck One.dck", "Deck Two.dck", "-D", "decks",
                "-t", "RoundRobin", "-p", "2", "-s", "1001"});
        assertNotNull(tournamentParams);
        assertEquals("RoundRobin", tournamentParams.get("t").get(0));
        assertEquals("2", tournamentParams.get("p").get(0));
    }

    @Test
    public void emptyArgumentIsRejectedWithoutIndexingFailure() {
        try {
            SimulateMatch.parseAndValidateArguments(new String[] {"sim", "-f", "Commander", "-d", "a.dck", ""});
            fail("Expected empty argument to be rejected");
        } catch (IllegalArgumentException e) {
            assertTrue(e.getMessage().contains("Empty argument"));
        }
    }
}
