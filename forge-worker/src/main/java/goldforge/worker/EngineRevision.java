package goldforge.worker;

import forge.util.BuildInfo;

/**
 * Reports the engine code revision used for a worker result.
 *
 * <p>Callers packaging or running a proof can pass {@code -Dgoldforge.engineRevision=<sha>}.
 * Otherwise the best revision/version available from the Forge artifacts is used.</p>
 */
final class EngineRevision {
    private EngineRevision() {
    }

    static String current() {
        final String property = System.getProperty("goldforge.engineRevision");
        if (property != null && !property.isBlank()) {
            return property.trim();
        }
        final String version = BuildInfo.getVersionString();
        return version == null || version.isBlank() ? "unversioned" : version;
    }

    static String version() {
        final String version = BuildInfo.getVersionString();
        return version == null || version.isBlank() ? "unversioned" : version;
    }
}
