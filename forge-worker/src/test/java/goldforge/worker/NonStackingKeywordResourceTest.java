package goldforge.worker;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.expectThrows;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.testng.annotations.Test;

import forge.game.card.CardUtil;

/**
 * Regression tests for defensive normalization of NonStackingKWList.txt entries.
 */
public class NonStackingKeywordResourceTest {
    @Test
    public void realResourceNormalizesSplitSecondAndClassifiesItAsNonStacking() {
        final BootstrapContext context = TestFixtures.bootstrap();

        assertNotNull(context);
        assertTrue(CardUtil.NON_STACKING_LIST.contains("Split Second"),
                "real NonStackingKWList.txt must load normalized Split Second");
        assertFalse(CardUtil.NON_STACKING_LIST.contains("Split Second "),
                "raw trailing-space entry must not be retained");
        assertFalse(CardUtil.isStackingKeyword("Split Second"),
                "Split Second must be classified as non-stacking");
        assertFalse(CardUtil.isStackingKeyword("Flying"));
        assertFalse(CardUtil.isStackingKeyword("Lifelink"));
        assertTrue(CardUtil.isStackingKeyword("Kicker"),
                "unlisted keywords must remain stacking keywords");
    }

    @Test
    public void fixtureNormalizesEdgeWhitespaceAndPreservesInternalWhitespace() throws IOException {
        final Path root = Files.createTempDirectory("goldforge-worker-nonstacking-");
        try {
            writeKeywordFile(root, "  Split Second  \n\tLifelink\t\n  Custom  Keyword  \n\tInternal\tSpace\t\n");
            final List<String> original = new ArrayList<>(CardUtil.NON_STACKING_LIST);
            try {
                CardUtil.NON_STACKING_LIST.clear();
                HeadlessBootstrap.loadNonStackingKeywords(new ResourceManifest(root));

                assertEquals(CardUtil.NON_STACKING_LIST,
                        List.of("Split Second", "Lifelink", "Custom  Keyword", "Internal\tSpace"));
                assertFalse(CardUtil.isStackingKeyword("Split Second"));
                assertFalse(CardUtil.isStackingKeyword("Lifelink"));
                assertFalse(CardUtil.isStackingKeyword("Custom  Keyword"));
                assertFalse(CardUtil.isStackingKeyword("Internal\tSpace"));
                assertTrue(CardUtil.isStackingKeyword("Split Second "),
                        "un-normalized padded input must not match the normalized entry");
                assertTrue(CardUtil.isStackingKeyword("Kicker"));
            } finally {
                CardUtil.NON_STACKING_LIST.clear();
                CardUtil.NON_STACKING_LIST.addAll(original);
            }
        } finally {
            TestFixtures.deleteRecursively(root);
        }
    }

    @Test
    public void fixtureSkipsBlankAndWhitespaceOnlyLines() throws IOException {
        final Path root = Files.createTempDirectory("goldforge-worker-nonstacking-blank-");
        try {
            writeKeywordFile(root, "Lifelink\n\n   \n\t \nFlying\n");
            final List<String> original = new ArrayList<>(CardUtil.NON_STACKING_LIST);
            try {
                CardUtil.NON_STACKING_LIST.clear();
                HeadlessBootstrap.loadNonStackingKeywords(new ResourceManifest(root));

                assertEquals(CardUtil.NON_STACKING_LIST, List.of("Lifelink", "Flying"));
                assertFalse(CardUtil.NON_STACKING_LIST.contains(""));
                assertFalse(CardUtil.isStackingKeyword("Lifelink"));
                assertFalse(CardUtil.isStackingKeyword("Flying"));
            } finally {
                CardUtil.NON_STACKING_LIST.clear();
                CardUtil.NON_STACKING_LIST.addAll(original);
            }
        } finally {
            TestFixtures.deleteRecursively(root);
        }
    }

    @Test
    public void fixtureWhitespaceOnlyEntriesStillProduceNoKeywordsFailure() throws IOException {
        final Path root = Files.createTempDirectory("goldforge-worker-nonstacking-empty-");
        try {
            writeKeywordFile(root, "  \n\t\n");
            final List<String> original = new ArrayList<>(CardUtil.NON_STACKING_LIST);
            try {
                CardUtil.NON_STACKING_LIST.clear();
                final BootstrapException error = expectThrows(BootstrapException.class,
                        () -> HeadlessBootstrap.loadNonStackingKeywords(new ResourceManifest(root)));

                assertEquals(error.category(), "invalid-resource");
                assertTrue(error.getMessage().contains("produced no keywords"),
                        "unexpected message: " + error.getMessage());
                assertTrue(CardUtil.NON_STACKING_LIST.isEmpty());
            } finally {
                CardUtil.NON_STACKING_LIST.clear();
                CardUtil.NON_STACKING_LIST.addAll(original);
            }
        } finally {
            TestFixtures.deleteRecursively(root);
        }
    }

    private static void writeKeywordFile(final Path root, final String content) throws IOException {
        final Path file = root.resolve("lists/NonStackingKWList.txt");
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }
}
