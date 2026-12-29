package goldforge.worker;

import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import org.testng.annotations.Test;

/**
 * Evidence tests that the worker compiles and runs without Forge GUI modules or desktop services.
 */
public class GuiIndependenceTest {
    @Test
    public void runtimeClasspathContainsNoForgeGuiModules() {
        final String classpath = System.getProperty("java.class.path", "");
        final List<String> guiEntries = new ArrayList<>();
        for (final String entry : classpath.split(File.pathSeparator)) {
            if (entry.isBlank()) {
                continue;
            }
            final Path path = Path.of(entry).toAbsolutePath().normalize();
            for (final Path part : path) {
                if (part.toString().toLowerCase(Locale.ROOT).startsWith("forge-gui")) {
                    guiEntries.add(entry);
                    break;
                }
            }
        }
        assertTrue(guiEntries.isEmpty(), "Forge GUI modules must not be on the worker classpath: " + guiEntries);
    }

    @Test
    public void forgeGuiEntryPointsAreAbsentFromClasspath() {
        final ClassLoader loader = GuiIndependenceTest.class.getClassLoader();
        assertNull(loader.getResource("forge/model/FModel.class"),
                "forge.model.FModel (forge-gui) must not be loadable from the worker classpath");
        assertNull(loader.getResource("forge/gui/GuiBase.class"),
                "forge.gui.GuiBase (forge-gui) must not be loadable from the worker classpath");
        assertNull(loader.getResource("forge/gui/FThreads.class"),
                "forge.gui.FThreads (forge-gui) must not be loadable from the worker classpath");
        assertNull(loader.getResource("forge/player/GamePlayerUtil.class"),
                "forge.player.GamePlayerUtil (forge-gui) must not be loadable from the worker classpath");
        assertNull(loader.getResource("forge/GuiDesktop.class"),
                "forge.GuiDesktop (forge-gui-desktop) must not be loadable from the worker classpath");
        assertNull(loader.getResource("forge/localinstance/properties/ForgeConstants.class"),
                "forge.localinstance.ForgeConstants (forge-gui) must not be loadable from the worker classpath");
    }

    @Test
    public void workerSourcesDoNotImportGuiOrDesktopApis() throws IOException {
        final Path sourceDir = TestFixtures.repositoryRoot().resolve("forge-worker/src/main/java");
        assertTrue(Files.isDirectory(sourceDir));
        final List<String> forbidden = List.of(
                "forge.gui", "forge.model", "forge.localinstance", "forge.player.GamePlayerUtil",
                "forge.GuiDesktop", "forge.GuiBase", "javax.swing", "java.awt", "javafx",
                "javax.imageio", "javax.sound", "java.applet");
        final List<String> violations = new ArrayList<>();
        int files = 0;
        try (Stream<Path> walk = Files.walk(sourceDir)) {
            for (final Path file : walk.filter(p -> p.toString().endsWith(".java")).toList()) {
                files++;
                for (final String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                    final String trimmed = line.trim();
                    if (!trimmed.startsWith("import ")) {
                        continue;
                    }
                    for (final String banned : forbidden) {
                        if (trimmed.contains(banned)) {
                            violations.add(file.getFileName() + ": " + trimmed);
                        }
                    }
                }
            }
        }
        assertTrue(files >= 20, "expected to scan worker sources, scanned " + files);
        assertTrue(violations.isEmpty(), "forbidden GUI/desktop imports: " + violations);
    }

    @Test
    public void workerModulePomsDoNotReferenceForgeGuiModules() throws IOException {
        final Path root = TestFixtures.repositoryRoot();
        for (final String pom : List.of("forge-worker/pom.xml", "forge-ai/pom.xml",
                "forge-game/pom.xml", "forge-core/pom.xml")) {
            final String text = Files.readString(root.resolve(pom), StandardCharsets.UTF_8);
            assertFalse(text.contains("<artifactId>forge-gui</artifactId>"),
                    pom + " must not depend on forge-gui");
            assertFalse(text.contains("<artifactId>forge-gui-desktop</artifactId>"),
                    pom + " must not depend on forge-gui-desktop");
            assertFalse(text.contains("<artifactId>forge-gui-mobile</artifactId>"),
                    pom + " must not depend on forge-gui-mobile");
        }
        final String workerPom = Files.readString(root.resolve("forge-worker/pom.xml"), StandardCharsets.UTF_8);
        assertTrue(workerPom.contains("<artifactId>forge-ai</artifactId>"),
                "forge-worker should depend on forge-ai");
        assertTrue(workerPom.contains("<groupId>org.testng</groupId>"),
                "forge-worker should have TestNG as its test-only framework");
    }

    @Test
    public void testJvmIsHeadlessAndNoAwtOrFxThreadsAreAlive() {
        assertNotNull(System.getProperty("java.awt.headless"));
        assertTrue(Boolean.parseBoolean(System.getProperty("java.awt.headless")),
                "worker tests must run with java.awt.headless=true");
        final List<String> guiThreads = new ArrayList<>();
        for (final Thread thread : Thread.getAllStackTraces().keySet()) {
            final String name = thread.getName().toLowerCase(Locale.ROOT);
            if (name.startsWith("awt-") || name.contains("java2d") || name.contains("javafx")
                    || name.contains("appkit") || name.contains("eventqueue")) {
                guiThreads.add(thread.getName());
            }
        }
        assertTrue(guiThreads.isEmpty(), "desktop UI threads must not start in the worker JVM: " + guiThreads);
    }
}
