package goldforge.worker;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

/**
 * Goldforge-owned manifest of the Forge runtime resources used by the headless worker.
 *
 * <p>The worker reads the upstream resource tree (normally {@code forge-gui/res}) without
 * modifying it. Optional entries are reported when absent but do not fail bootstrap; missing
 * required entries do.</p>
 */
public final class ResourceManifest {
    public record Resource(String logicalName, String relativePath, boolean required, boolean directory,
                           String purpose) {
    }

    public record ResourceStatus(Resource resource, boolean present, String resolvedPath, String problem) {
    }

    private static final List<Resource> RESOURCES = List.of(
            new Resource("card-scripts", "cardsfolder", true, true, "card scripts"),
            new Resource("token-scripts", "tokenscripts", true, true, "token scripts"),
            new Resource("editions", "editions", true, true, "card edition definitions"),
            new Resource("formats", "formats", true, true, "format definitions"),
            new Resource("ai-profiles", "ai", true, true, "AI profiles"),
            new Resource("commander-format", "formats/Casual/Commander.txt", true, false,
                    "Commander format definition"),
            new Resource("english-localization", "languages/en-US.properties", true, false,
                    "English localization bundle"),
            new Resource("type-lists", "lists/TypeLists.txt", true, false, "card type lists"),
            new Resource("non-stacking-keywords", "lists/NonStackingKWList.txt", true, false,
                    "non-stacking keyword list"),

            new Resource("print-tags", "blockdata/printtags.txt", false, false, "edition print tags"),
            new Resource("set-lookup", "setlookup", false, true, "card image set lookup data"),
            new Resource("ai-card-roles", "lists/ai-card-roles.txt", false, false, "AI card roles"),
            new Resource("commander-bracket-combos", "lists/commander-bracket-combos.txt", false, false,
                    "Commander bracket combo list"),
            new Resource("ai-commander-combos", "lists/ai-commander-combos.txt", false, false,
                    "AI Commander combo list"),
            new Resource("ai-combos", "lists/ai-combos.txt", false, false, "AI metagame combo list"));

    private final Path root;

    public ResourceManifest(final Path root) {
        this.root = root.toAbsolutePath().normalize();
    }

    public Path root() {
        return root;
    }

    public static List<Resource> resources() {
        return RESOURCES;
    }

    public Path resolve(final String relativePath) {
        return root.resolve(relativePath).normalize();
    }

    public ManifestReport validate() {
        final List<ResourceStatus> statuses = new ArrayList<>();
        final boolean rootIsDirectory = Files.isDirectory(root);
        if (!rootIsDirectory) {
            statuses.add(new ResourceStatus(new Resource("resources-root", ".", true, true,
                    "resource root directory"), false, ".", "resource root is not a directory: " + root));
            return new ManifestReport(root.toString(), statuses);
        }
        for (final Resource resource : RESOURCES) {
            final Path path = resolve(resource.relativePath());
            boolean present = false;
            String problem = null;
            if (resource.directory()) {
                if (!Files.isDirectory(path)) {
                    problem = "missing directory";
                } else {
                    final String contentProblem = checkDirectoryContent(path, resource);
                    if (contentProblem == null) {
                        present = true;
                    } else {
                        problem = contentProblem;
                    }
                }
            } else if (!Files.isRegularFile(path)) {
                problem = "missing file";
            } else {
                present = true;
            }
            statuses.add(new ResourceStatus(resource, present, resource.relativePath(), problem));
        }
        return new ManifestReport(root.toString(), statuses);
    }

    private static String checkDirectoryContent(final Path path, final Resource resource) {
        try (Stream<Path> stream = Files.list(path)) {
            if (stream.findAny().isEmpty()) {
                return "directory is empty";
            }
        } catch (final IOException e) {
            return "cannot list directory: " + e.getMessage();
        }

        if ("ai-profiles".equals(resource.logicalName())) {
            try (Stream<Path> stream = Files.list(path)) {
                final boolean hasProfile = stream.anyMatch(p -> Files.isRegularFile(p)
                        && p.getFileName().toString().endsWith(".ai"));
                if (!hasProfile) {
                    return "directory contains no .ai profiles";
                }
            } catch (final IOException e) {
                return "cannot list AI profile directory: " + e.getMessage();
            }
        }
        return null;
    }

    public static List<Resource> requiredResources() {
        final List<Resource> required = new ArrayList<>();
        for (final Resource resource : RESOURCES) {
            if (resource.required()) {
                required.add(resource);
            }
        }
        return Collections.unmodifiableList(required);
    }
}
