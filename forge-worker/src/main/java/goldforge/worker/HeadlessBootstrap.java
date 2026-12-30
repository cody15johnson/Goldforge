package goldforge.worker;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

import forge.CardStorageReader;
import forge.ImageKeys;
import forge.MulliganDefs;
import forge.StaticData;
import forge.ai.AiProfileUtil;
import forge.ai.simulation.AiCardLists;
import forge.ai.simulation.ComboCatalog;
import forge.card.CardAiHints;
import forge.card.CardType;
import forge.game.GameFormat;
import forge.game.card.CardUtil;
import forge.util.CardTranslation;
import forge.util.FileSection;
import forge.util.FileUtil;
import forge.util.Lang;
import forge.util.Localizer;

/**
 * Minimal Goldforge-owned headless bootstrap of the Forge engine, rules, and AI.
 *
 * <p>This class deliberately avoids {@code FModel}, {@code ForgeConstants}, desktop services,
 * GUI preferences, and {@code GamePlayerUtil}. It initializes only the language, dynamic type
 * and keyword tables, card/token readers, editions, formats, AI profiles, AI static lists and
 * explicit rules settings needed to run a game through the engine APIs in {@code forge-game}.</p>
 */
public final class HeadlessBootstrap {
    public static final String LANGUAGE = "en-US";
    public static final String CARD_ART_PREFERENCE = "latest";

    private HeadlessBootstrap() {
    }

    public static BootstrapContext bootstrap(final Path resourcesRoot, final MulliganDefs.MulliganRule mulliganRule)
            throws BootstrapException {
        final long startNanos = System.nanoTime();
        final ResourceManifest manifest = new ResourceManifest(resourcesRoot);
        final ManifestReport report = manifest.validate();
        if (!report.ok()) {
            throw new BootstrapException("missing-resource",
                    "Required resource manifest is incomplete for " + manifest.root()
                            + "; missing required: " + String.join(", ", report.missingRequired()));
        }

        Path tempRoot = null;
        try {
            final Path languagesDir = manifest.resolve("languages");
            Lang.createInstance(LANGUAGE);
            Localizer.getInstance().initialize(LANGUAGE, languagesDir.toString());
            CardTranslation.preloadTranslation(LANGUAGE, languagesDir.toString());

            loadDynamicGameData(manifest);

            tempRoot = Files.createTempDirectory("goldforge-worker-");
            final Path customEditions = Files.createDirectory(tempRoot.resolve("editions"));
            final Path customFormats = Files.createDirectory(tempRoot.resolve("formats"));
            initializeHeadlessImageKeys(tempRoot.resolve("no-images").toString());

            final CardStorageReader cardReader = new CardStorageReader(
                    manifest.resolve("cardsfolder").toString(), null, false);
            final CardStorageReader tokenReader = new CardStorageReader(
                    manifest.resolve("tokenscripts").toString(), null, false);

            final String setLookupFolder = report.isPresent("setlookup")
                    ? manifest.resolve("setlookup").toString()
                    : tempRoot.resolve("no-setlookup").toString();

            final StaticData staticData = new StaticData(
                    cardReader, tokenReader, null, null,
                    manifest.resolve("editions").toString(),
                    customEditions.toString(),
                    manifest.resolve("blockdata").toString(),
                    setLookupFolder,
                    CARD_ART_PREFERENCE,
                    false,
                    false,
                    false);

            final GameFormat.Collection formats = new GameFormat.Collection(
                    new GameFormat.Reader(manifest.resolve("formats").toFile(), customFormats.toFile(), false));
            final GameFormat commanderFormat = formats.getFormat("Commander");
            if (commanderFormat == null) {
                throw new BootstrapException("invalid-resource",
                        "Commander format was not loaded from " + manifest.resolve("formats/Casual/Commander.txt"));
            }
            applyFormatPredicates(staticData, formats, commanderFormat);

            staticData.setFilteredHandsEnabled(false);
            staticData.setMulliganRule(mulliganRule);

            final String aiProfileDir = manifest.resolve("ai").toString();
            AiProfileUtil.loadAllProfiles(aiProfileDir);
            final List<String> availableProfiles = new ArrayList<>(AiProfileUtil.getAvailableProfiles());
            Collections.sort(availableProfiles);
            if (availableProfiles.isEmpty()) {
                throw new BootstrapException("invalid-resource",
                        "No AI profiles were loaded from " + aiProfileDir);
            }
            AiProfileUtil.setAiSideboardingMode(AiProfileUtil.AISideboardingMode.Off);

            configureAiStaticData(manifest);

            final List<String> warnings = new ArrayList<>();
            for (final String missing : report.missingOptional()) {
                warnings.add("Optional resource missing: " + missing);
            }
            final long durationMs = elapsedMillis(startNanos);
            return new BootstrapContext(manifest, report, staticData, formats, commanderFormat,
                    availableProfiles, warnings, durationMs);
        } catch (final BootstrapException e) {
            throw e;
        } catch (final Exception e) {
            throw new BootstrapException("bootstrap-error",
                    "Headless bootstrap failed: " + describe(e), e);
        } finally {
            deleteRecursively(tempRoot);
        }
    }

    private static void initializeHeadlessImageKeys(final String noImagesDir) {
        // ImageKeys is a forge-core static lookup table used during deck/card processing. FModel
        // normally initializes it from desktop ForgeConstants; headless bootstrap points every
        // image directory at an empty temp location so no desktop or image services are touched.
        ImageKeys.initializeDirs(noImagesDir, Collections.emptyMap(), noImagesDir, noImagesDir,
                noImagesDir, noImagesDir, noImagesDir, noImagesDir, noImagesDir);
    }

    private static void applyFormatPredicates(final StaticData staticData, final GameFormat.Collection formats,
                                              final GameFormat commanderFormat) {
        setIfPresent(staticData, formats, "Standard", staticData::setStandardPredicate);
        setIfPresent(staticData, formats, "Pioneer", staticData::setPioneerPredicate);
        setIfPresent(staticData, formats, "Modern", staticData::setModernPredicate);
        staticData.setCommanderPredicate(commanderFormat.getFilterRules());
        setIfPresent(staticData, formats, "Oathbreaker", staticData::setOathbreakerPredicate);
        setIfPresent(staticData, formats, "Brawl", staticData::setBrawlPredicate);
        final GameFormat duelCommander = formats.getFormat("Duel Commander");
        if (duelCommander != null) {
            staticData.setDuelCommanderPredicate(duelCommander.getFilterRules());
            staticData.setDuelCommanderCommanderPredicate(rules ->
                    !duelCommander.getBannedCardNames().contains(rules.getName())
                            && !duelCommander.getBannedAsCommanderCardNames().contains(rules.getName()));
            staticData.setDuelCommanderCompanionPredicate(rules ->
                    !duelCommander.getBannedAsCompanionCardNames().contains(rules.getName()));
        }
    }

    private static void setIfPresent(final StaticData staticData, final GameFormat.Collection formats,
                                     final String name, final java.util.function.Consumer<Predicate<forge.item.PaperCard>> setter) {
        final GameFormat format = formats.getFormat(name);
        if (format != null) {
            setter.accept(format.getFilterRules());
        }
    }

    private static void configureAiStaticData(final ResourceManifest manifest) {
        final Path roles = manifest.resolve("lists/ai-card-roles.txt");
        final Path bracketCombos = manifest.resolve("lists/commander-bracket-combos.txt");
        final Path commanderCombos = manifest.resolve("lists/ai-commander-combos.txt");
        final Path combos = manifest.resolve("lists/ai-combos.txt");

        final Supplier<List<String>> rolesSupplier = () -> FileUtil.readFile(roles.toFile());
        final Supplier<List<String>> bracketSupplier = () -> FileUtil.readFile(bracketCombos.toFile());
        final Supplier<List<String>> commanderSupplier = () -> FileUtil.readFile(commanderCombos.toFile());
        final Supplier<List<String>> comboSupplier = () -> FileUtil.readFile(combos.toFile());

        @SuppressWarnings("unchecked")
        final Supplier<List<String>>[] comboSuppliers = new Supplier[] {bracketSupplier, commanderSupplier};
        AiCardLists.configure(rolesSupplier, comboSuppliers);
        ComboCatalog.configure(comboSupplier);
        CardAiHints.setKeptForFlatMc(name -> false);
    }

    private static void loadDynamicGameData(final ResourceManifest manifest) {
        if (!CardType.Constant.LOADED.isSet()) {
            final Path typeListFile = manifest.resolve("lists/TypeLists.txt");
            final Map<String, List<String>> contents = FileSection.parseSections(
                    FileUtil.readFile(typeListFile.toFile()));
            if (contents.isEmpty()) {
                throw new BootstrapException("invalid-resource",
                        "TypeLists.txt contains no sections: " + typeListFile);
            }
            for (final Map.Entry<String, List<String>> entry : contents.entrySet()) {
                CardType.Helper.parseTypes(entry.getKey(), entry.getValue());
            }
            CardType.Constant.LOADED.set();
        }

        loadNonStackingKeywords(manifest);
    }

    static void loadNonStackingKeywords(final ResourceManifest manifest) {
        if (!CardUtil.NON_STACKING_LIST.isEmpty()) {
            return;
        }

        final Path keywordFile = manifest.resolve("lists/NonStackingKWList.txt");
        final List<String> lines = FileUtil.readFile(keywordFile.toFile());
        if (lines.isEmpty()) {
            throw new BootstrapException("invalid-resource",
                    "NonStackingKWList.txt is empty: " + keywordFile);
        }
        for (final String line : lines) {
            final String keyword = line.trim();
            if (keyword.length() > 1) {
                CardUtil.NON_STACKING_LIST.add(keyword);
            }
        }
        if (CardUtil.NON_STACKING_LIST.isEmpty()) {
            throw new BootstrapException("invalid-resource",
                    "NonStackingKWList.txt produced no keywords: " + keywordFile);
        }
    }

    private static void deleteRecursively(final Path path) {
        if (path == null || !Files.exists(path)) {
            return;
        }
        try (var walk = Files.walk(path)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (final IOException ignored) {
                    // Best-effort cleanup of temporary bootstrap directories.
                }
            });
        } catch (final IOException ignored) {
            // Best-effort cleanup of temporary bootstrap directories.
        }
    }

    static long elapsedMillis(final long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000L;
    }

    static String describe(final Throwable t) {
        final String message = t.getMessage();
        return message == null || message.isBlank() ? t.getClass().getName() : t.getClass().getSimpleName() + ": " + message;
    }
}
