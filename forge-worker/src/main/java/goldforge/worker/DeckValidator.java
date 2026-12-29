package goldforge.worker;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import forge.card.CardDb;
import forge.card.CardRules;
import forge.deck.CardPool;
import forge.deck.Deck;
import forge.deck.DeckFormat;
import forge.deck.DeckSection;
import forge.deck.io.DeckSerializer;
import forge.game.GameFormat;
import forge.item.PaperCard;
import forge.util.FileSection;
import forge.util.FileUtil;

/**
 * Parses and validates a Commander deck using Forge's own deck parser and conformance checks.
 *
 * <p>Structural checks in {@link #readStructure(Path, String)} run before engine bootstrap and
 * require no Forge static data. Card resolution and legality checks in
 * {@link #resolveAndValidate(BootstrapContext, DeckInput, String)} run after bootstrap and
 * reject unknown/unsupported cards explicitly before Forge can substitute placeholder cards.</p>
 */
final class DeckValidator {
    private DeckValidator() {
    }

    record DeckInput(Path path, String sha256, String name, int mainCardCount, int sideboardCardCount,
                     Map<String, List<String>> sections) {
    }

    record ValidatedDeck(Deck deck, DeckSummary summary) {
    }

    /**
     * Reads the raw file once, computes its SHA-256, and parses/validates the deck's structure
     * and metadata from those same bytes using Forge's UTF-8 line and section parsing behavior.
     * This does not touch Forge static state.
     */
    static DeckInput readStructure(final Path deckPath, final String role) {
        final Path path = deckPath.toAbsolutePath().normalize();
        if (!Files.isRegularFile(path)) {
            throw new InvalidInputException("deck-missing",
                    role + " deck is missing or not a regular file: " + path);
        }
        final byte[] raw;
        try {
            raw = Files.readAllBytes(path);
        } catch (final IOException e) {
            throw new InvalidInputException("deck-unreadable",
                    role + " deck could not be read: " + path + " (" + e.getMessage() + ")", e);
        }
        if (raw.length == 0) {
            throw new InvalidInputException("deck-malformed", role + " deck file is empty: " + path);
        }
        final String sha256 = sha256(raw);

        final Map<String, List<String>> sections = parseSections(raw, path, role);
        final List<String> mainLines = sectionLines(sections, "Main");
        if (mainLines == null || processCardList(mainLines, role).isEmpty()) {
            throw new InvalidInputException("deck-malformed",
                    role + " deck has no non-empty [Main] section: " + path);
        }
        final List<String> commanderLines = sectionLines(sections, "Commander");
        if (commanderLines == null || processCardList(commanderLines, role).isEmpty()) {
            throw new InvalidInputException("deck-malformed",
                    role + " deck has no non-empty [Commander] section: " + path);
        }
        validateCardLineSyntax(sections, role);

        final Deck parsed = parseDeckSections(sections, role, path);
        if (parsed == null) {
            throw new InvalidInputException("deck-malformed",
                    role + " deck is missing a [metadata] or [general] section: " + path);
        }
        final String deckName = parsed.getName();
        if (deckName == null || deckName.isBlank()) {
            throw new InvalidInputException("deck-malformed",
                    role + " deck has no Name in its metadata: " + path);
        }

        final int mainCount = countCards(mainLines, role);
        final List<String> sideboardLines = sectionLines(sections, "Sideboard");
        final int sideboardCount = sideboardLines == null ? 0 : countCards(sideboardLines, role);
        return new DeckInput(path, sha256, deckName, mainCount, sideboardCount, sections);
    }

    /**
     * Resolves every card through Forge's deck loader and checks Commander legality through both
     * Forge's {@link DeckFormat#Commander} and the loaded {@code Commander} game format.
     */
    static ValidatedDeck resolveAndValidate(final BootstrapContext context, final DeckInput input,
                                            final String role) {
        final Deck deck = parseDeckSections(input.sections(), role, input.path());
        if (deck == null) {
            throw new InvalidInputException("deck-malformed",
                    role + " deck metadata could not be read: " + input.path());
        }

        final CardPool main;
        final List<PaperCard> commanderCards;
        main = deck.getMain();
        if (main == null || main.isEmpty()) {
            throw new InvalidInputException("deck-malformed",
                    role + " deck has no cards in its Main section: " + input.path());
        }
        commanderCards = new ArrayList<>(deck.getCommanders());
        if (commanderCards.isEmpty()) {
            throw new InvalidInputException("deck-malformed",
                    role + " deck has no cards in its Commander section: " + input.path());
        }
        for (final Map.Entry<DeckSection, CardPool> section : deck) {
            for (final Map.Entry<PaperCard, Integer> card : section.getValue()) {
                final PaperCard paperCard = card.getKey();
                final CardRules rules = paperCard == null ? null : paperCard.getRules();
                if (paperCard == null || rules == null || rules.isUnsupported()) {
                    final String cardName = paperCard == null ? "<null>" : paperCard.getName();
                    throw new InvalidInputException("deck-unknown-card",
                            role + " deck contains an unknown or unsupported card '" + cardName
                                    + "' in section " + section.getKey());
                }
            }
        }

        final String deckFormatProblem = DeckFormat.Commander.getDeckConformanceProblem(deck);
        final GameFormat commanderFormat = context.commanderFormat();
        final String gameFormatProblem = commanderFormat.getDeckConformanceProblem(deck);
        if (deckFormatProblem != null) {
            throw new InvalidInputException("deck-illegal",
                    role + " deck is not a legal Commander deck: " + deckFormatProblem);
        }
        if (gameFormatProblem != null) {
            throw new InvalidInputException("deck-format-violation",
                    role + " deck violates Commander format rules: " + gameFormatProblem);
        }

        final List<String> commanderNames = new ArrayList<>();
        for (final PaperCard commander : commanderCards) {
            commanderNames.add(commander.getName());
        }
        final CardPool sideboard = deck.get(DeckSection.Sideboard);
        final int sideboardCount = sideboard == null ? 0 : sideboard.countAll();
        final DeckSummary summary = new DeckSummary(input.path().toString(), input.sha256(), deck.getName(),
                main.countAll(), sideboardCount, commanderNames);
        return new ValidatedDeck(deck, summary);
    }

    private static List<String> sectionLines(final Map<String, List<String>> sections, final String sectionName) {
        for (final Map.Entry<String, List<String>> entry : sections.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(sectionName)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private static Map<String, List<String>> parseSections(final byte[] raw, final Path path,
                                                            final String role) {
        try {
            final List<String> lines = FileUtil.readAllLines(
                    new InputStreamReader(new ByteArrayInputStream(raw), StandardCharsets.UTF_8));
            final Map<String, List<String>> sections = FileSection.parseSections(lines);
            if (sections.isEmpty()) {
                throw new InvalidInputException("deck-malformed", role + " deck has no sections: " + path);
            }
            return sections;
        } catch (final InvalidInputException e) {
            throw e;
        } catch (final RuntimeException e) {
            throw new InvalidInputException("deck-malformed",
                    role + " deck sections could not be parsed: " + describe(e), e);
        }
    }

    private static Deck parseDeckSections(final Map<String, List<String>> sections, final String role,
                                          final Path path) {
        try {
            return DeckSerializer.fromSections(sections);
        } catch (final RuntimeException e) {
            throw new InvalidInputException("deck-malformed",
                    role + " deck could not be parsed: " + describe(e) + " in " + path, e);
        }
    }

    private static int countCards(final List<String> lines, final String role) {
        int count = 0;
        for (final var pair : processCardList(lines, role)) {
            count += pair.getRight();
        }
        return count;
    }

    private static List<org.apache.commons.lang3.tuple.Pair<String, Integer>> processCardList(
            final List<String> lines, final String role) {
        try {
            return CardPool.processCardList(lines);
        } catch (final RuntimeException e) {
            throw new InvalidInputException("deck-malformed",
                    role + " deck has an invalid card list entry: " + describe(e), e);
        }
    }

    private static void validateCardLineSyntax(final Map<String, List<String>> sections, final String role) {
        for (final Map.Entry<String, List<String>> entry : sections.entrySet()) {
            final DeckSection section = DeckSection.smartValueOf(entry.getKey());
            if (section == null) {
                continue;
            }
            for (final String rawLine : entry.getValue()) {
                final String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#") || line.startsWith(";")) {
                    continue;
                }
                final var parsed = processCardList(List.of(line), role);
                if (parsed.isEmpty()) {
                    throw new InvalidInputException("deck-malformed",
                            role + " deck has an unparseable line in [" + entry.getKey() + "]: " + line);
                }
                for (final var pair : parsed) {
                    try {
                        CardDb.CardRequest.fromString(pair.getLeft());
                    } catch (final RuntimeException e) {
                        throw new InvalidInputException("deck-malformed",
                                role + " deck has an unparseable card entry in [" + entry.getKey()
                                        + "]: " + line, e);
                    }
                }
            }
        }
    }

    private static String sha256(final byte[] bytes) {
        try {
            final MessageDigest digest = MessageDigest.getInstance("SHA-256");
            final byte[] hash = digest.digest(bytes);
            final StringBuilder hex = new StringBuilder(hash.length * 2);
            for (final byte b : hash) {
                hex.append(Character.forDigit((b >>> 4) & 0xF, 16));
                hex.append(Character.forDigit(b & 0xF, 16));
            }
            return hex.toString();
        } catch (final NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    private static String describe(final Throwable t) {
        final String message = t.getMessage();
        return message == null || message.isBlank()
                ? t.getClass().getName()
                : t.getClass().getSimpleName() + ": " + message;
    }
}
