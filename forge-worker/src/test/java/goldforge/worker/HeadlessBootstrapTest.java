package goldforge.worker;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.testng.annotations.Test;

import forge.MulliganDefs;

/**
 * Tests for the Goldforge-owned headless bootstrap and resource manifest.
 */
public class HeadlessBootstrapTest {
    @Test
    public void successfulBootstrapLoadsEngineRulesAndProfiles() {
        final BootstrapContext context = TestFixtures.bootstrap();

        assertNotNull(context);
        assertTrue(context.manifestReport().ok(), "required manifest resources must be present");
        assertEquals(context.manifestReport().missingRequired(), java.util.List.of());
        assertEquals(context.manifestReport().missingOptional(), java.util.List.of(),
                "all currently packaged optional resources should be present in forge-gui/res");
        assertEquals(context.warnings(), java.util.List.of());
        assertNotNull(context.staticData());
        assertNotNull(context.staticData().getCommanderPredicate(),
                "Commander predicate must be installed before deck validation");
        assertNotNull(context.formats());
        assertNotNull(context.commanderFormat());
        assertEquals(context.commanderFormat().getName(), "Commander");
        assertTrue(context.availableProfiles().containsAll(
                        java.util.List.of("Cautious", "Default", "Experimental", "Hard", "Hardest", "Reckless")),
                "expected packaged AI profiles, got " + context.availableProfiles());
        assertTrue(context.durationMs() >= 0L);
    }

    @Test
    public void manifestReportsMissingOptionalResourcesWithoutFailing() throws IOException {
        final Path root = Files.createTempDirectory("goldforge-worker-manifest-optional-");
        try {
            createMinimalResourceTree(root, true);
            final ManifestReport report = new ResourceManifest(root).validate();

            assertTrue(report.ok(), "optional resources must not fail validation: " + report.missingRequired());
            assertEquals(report.missingRequired(), java.util.List.of());
            assertTrue(report.missingOptional().contains("blockdata/printtags.txt"));
            assertTrue(report.missingOptional().contains("setlookup"));
            assertTrue(report.missingOptional().contains("lists/ai-card-roles.txt"));
            assertTrue(report.missingOptional().contains("lists/commander-bracket-combos.txt"));
            assertTrue(report.missingOptional().contains("lists/ai-commander-combos.txt"));
            assertTrue(report.missingOptional().contains("lists/ai-combos.txt"));
            assertTrue(report.isPresent("cardsfolder"));
            assertFalse(report.isPresent("setlookup"));
        } finally {
            TestFixtures.deleteRecursively(root);
        }
    }

    @Test
    public void manifestReportsMissingRequiredResource() throws IOException {
        final Path root = Files.createTempDirectory("goldforge-worker-manifest-required-");
        try {
            createMinimalResourceTree(root, false);
            final ManifestReport report = new ResourceManifest(root).validate();

            assertFalse(report.ok());
            assertTrue(report.missingRequired().contains("languages/en-US.properties"),
                    "missing required files: " + report.missingRequired());
        } finally {
            TestFixtures.deleteRecursively(root);
        }
    }

    @Test
    public void missingRequiredResourceFailsBootstrapWithInitFailure() throws IOException {
        final Path root = Files.createTempDirectory("goldforge-worker-missing-resources-");
        try {
            final WorkerRequest request = new WorkerRequest("missing-resources-job", root,
                    TestFixtures.DECK1, TestFixtures.DECK2, TestFixtures.PROFILE1, TestFixtures.PROFILE2,
                    TestFixtures.SEED, 60_000L, "London");
            final WorkerResult result = new HeadlessWorker().execute(request);

            assertEquals(result.status(), WorkerStatus.INIT_FAILURE);
            assertEquals(result.exitCode(), 3);
            assertFalse(result.completed());
            assertNotNull(result.error());
            assertEquals(result.error().category(), "missing-resource");
            assertTrue(result.error().message().contains("cardsfolder"),
                    "error should identify missing required resources: " + result.error().message());
            assertNotNull(result.resources());
            assertFalse(result.resources().ok());
            assertTrue(result.resources().missingRequired().contains("cardsfolder"));
            assertEquals(result.game(), null);
        } finally {
            TestFixtures.deleteRecursively(root);
        }
    }

    @Test
    public void syntheticBootstrapFailureIsClassifiedAsInitFailure() {
        final WorkerRequest request = TestFixtures.validRequest("bootstrap-failure-job");
        final HeadlessWorker worker = new HeadlessWorker(
                (resources, mulligan) -> {
                    throw new BootstrapException("synthetic-init", "intentional bootstrap failure");
                },
                (context, input) -> {
                    throw new AssertionError("game must not run after bootstrap failure");
                });

        final WorkerResult result = worker.execute(request);

        assertEquals(result.status(), WorkerStatus.INIT_FAILURE);
        assertEquals(result.exitCode(), 3);
        assertFalse(result.completed());
        assertEquals(result.error().category(), "synthetic-init");
        assertEquals(result.error().message(), "intentional bootstrap failure");
        assertEquals(result.game(), null);
        assertNotNull(result.deck1().sha256());
        assertNotNull(result.deck2().sha256());
    }

    @Test
    public void syntheticRuntimeBootstrapErrorIsInitFailureNotExecutionFailure() {
        final WorkerRequest request = TestFixtures.validRequest("bootstrap-runtime-error-job");
        final HeadlessWorker worker = new HeadlessWorker(
                (resources, mulligan) -> {
                    throw new IllegalStateException("unexpected bootstrap problem");
                },
                (context, input) -> {
                    throw new AssertionError("game must not run after bootstrap failure");
                });

        final WorkerResult result = worker.execute(request);

        assertEquals(result.status(), WorkerStatus.INIT_FAILURE);
        assertEquals(result.exitCode(), 3);
        assertEquals(result.error().category(), "bootstrap-error");
        assertTrue(result.error().message().contains("unexpected bootstrap problem"));
        assertEquals(result.game(), null);
    }

    private static void createMinimalResourceTree(final Path root, final boolean includeLocalization) throws IOException {
        writeFile(root.resolve("cardsfolder/placeholder.txt"), "placeholder\n");
        writeFile(root.resolve("tokenscripts/placeholder.txt"), "placeholder\n");
        writeFile(root.resolve("editions/placeholder.txt"), "placeholder\n");
        writeFile(root.resolve("formats/Casual/Commander.txt"), "[format]\n");
        writeFile(root.resolve("ai/Default.ai"), "Name=Default\n");
        if (includeLocalization) {
            writeFile(root.resolve("languages/en-US.properties"), "lblOk=OK\n");
        }
        writeFile(root.resolve("lists/TypeLists.txt"), "Basic\n");
        writeFile(root.resolve("lists/NonStackingKWList.txt"), "Lifelink\n");
    }

    private static void writeFile(final Path path, final String content) throws IOException {
        Files.createDirectories(path.getParent());
        Files.writeString(path, content, StandardCharsets.UTF_8);
    }

    @Test
    public void mulliganRuleSelectionIsExplicit() {
        assertEquals(MulliganDefs.MulliganRule.valueOf("London"), MulliganDefs.MulliganRule.London);
        final WorkerRequest request = new WorkerRequest("mulligan-job", TestFixtures.RESOURCES_ROOT,
                TestFixtures.DECK1, TestFixtures.DECK2, "Default", "Hard", 7L, 1000L, "Paris");
        assertEquals(request.mulligan(), "Paris");
        assertEquals(request.mulliganRule(), MulliganDefs.MulliganRule.Paris);
    }
}
