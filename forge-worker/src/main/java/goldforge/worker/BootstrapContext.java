package goldforge.worker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import forge.StaticData;
import forge.game.GameFormat;

/**
 * Initialized headless Forge state produced by {@link HeadlessBootstrap}.
 */
public final class BootstrapContext {
    private final ResourceManifest manifest;
    private final ManifestReport manifestReport;
    private final StaticData staticData;
    private final GameFormat.Collection formats;
    private final GameFormat commanderFormat;
    private final List<String> availableProfiles;
    private final List<String> warnings;
    private final long durationMs;

    BootstrapContext(final ResourceManifest manifest, final ManifestReport manifestReport,
                     final StaticData staticData, final GameFormat.Collection formats,
                     final GameFormat commanderFormat, final List<String> availableProfiles,
                     final List<String> warnings, final long durationMs) {
        this.manifest = manifest;
        this.manifestReport = manifestReport;
        this.staticData = staticData;
        this.formats = formats;
        this.commanderFormat = commanderFormat;
        this.availableProfiles = Collections.unmodifiableList(new ArrayList<>(availableProfiles));
        this.warnings = Collections.unmodifiableList(new ArrayList<>(warnings));
        this.durationMs = durationMs;
    }

    public ResourceManifest manifest() {
        return manifest;
    }

    public ManifestReport manifestReport() {
        return manifestReport;
    }

    public StaticData staticData() {
        return staticData;
    }

    public GameFormat.Collection formats() {
        return formats;
    }

    public GameFormat commanderFormat() {
        return commanderFormat;
    }

    public List<String> availableProfiles() {
        return availableProfiles;
    }

    public boolean hasProfile(final String profile) {
        return availableProfiles.contains(profile);
    }

    public List<String> warnings() {
        return warnings;
    }

    public long durationMs() {
        return durationMs;
    }
}
