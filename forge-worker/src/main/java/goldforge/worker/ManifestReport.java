package goldforge.worker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Result of checking a resource root against the headless resource manifest.
 */
public final class ManifestReport {
    private final String root;
    private final List<ResourceManifest.ResourceStatus> entries;
    private final List<String> missingRequired;
    private final List<String> missingOptional;

    ManifestReport(final String root, final List<ResourceManifest.ResourceStatus> entries) {
        this.root = root;
        this.entries = Collections.unmodifiableList(new ArrayList<>(entries));
        final List<String> required = new ArrayList<>();
        final List<String> optional = new ArrayList<>();
        for (final ResourceManifest.ResourceStatus status : entries) {
            if (!status.present()) {
                if (status.resource().required()) {
                    required.add(status.resource().relativePath());
                } else {
                    optional.add(status.resource().relativePath());
                }
            }
        }
        this.missingRequired = Collections.unmodifiableList(required);
        this.missingOptional = Collections.unmodifiableList(optional);
    }

    public String root() {
        return root;
    }

    public List<ResourceManifest.ResourceStatus> entries() {
        return entries;
    }

    public List<String> missingRequired() {
        return missingRequired;
    }

    public List<String> missingOptional() {
        return missingOptional;
    }

    public boolean ok() {
        return missingRequired.isEmpty();
    }

    public boolean isPresent(final String relativePath) {
        for (final ResourceManifest.ResourceStatus status : entries) {
            if (status.resource().relativePath().equals(relativePath)) {
                return status.present();
            }
        }
        return false;
    }

    public Map<String, Object> toJsonMap() {
        final Map<String, Object> out = new LinkedHashMap<>();
        out.put("root", root);
        out.put("ok", ok());
        out.put("missing_required", missingRequired);
        out.put("missing_optional", missingOptional);
        final List<Map<String, Object>> serialized = new ArrayList<>();
        for (final ResourceManifest.ResourceStatus status : entries) {
            final Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("name", status.resource().logicalName());
            entry.put("path", status.resource().relativePath());
            entry.put("required", status.resource().required());
            entry.put("directory", status.resource().directory());
            entry.put("present", status.present());
            serialized.add(entry);
        }
        out.put("entries", serialized);
        return out;
    }
}
