package goldforge.worker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * JSON summary of the headless bootstrap phase recorded in a worker result.
 */
public record BootstrapInfo(long durationMs, List<String> availableProfiles, List<String> warnings) {
    public BootstrapInfo {
        availableProfiles = Collections.unmodifiableList(new ArrayList<>(
                availableProfiles == null ? List.of() : availableProfiles));
        warnings = Collections.unmodifiableList(new ArrayList<>(warnings == null ? List.of() : warnings));
    }

    Map<String, Object> toJsonMap() {
        final Map<String, Object> out = new LinkedHashMap<>();
        out.put("duration_ms", durationMs);
        out.put("available_profiles", availableProfiles);
        out.put("warnings", warnings);
        return out;
    }
}
