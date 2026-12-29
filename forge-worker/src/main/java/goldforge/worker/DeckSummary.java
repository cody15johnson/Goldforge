package goldforge.worker;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Deck identity and structural summary recorded in a worker result.
 */
public final class DeckSummary {
    private final String path;
    private final String sha256;
    private final String name;
    private final Integer mainCardCount;
    private final Integer sideboardCardCount;
    private final List<String> commanders;

    DeckSummary(final String path, final String sha256, final String name,
                final Integer mainCardCount, final Integer sideboardCardCount,
                final List<String> commanders) {
        this.path = path;
        this.sha256 = sha256;
        this.name = name;
        this.mainCardCount = mainCardCount;
        this.sideboardCardCount = sideboardCardCount;
        this.commanders = commanders == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(commanders));
    }

    static DeckSummary pathOnly(final Path path) {
        return new DeckSummary(path.toAbsolutePath().normalize().toString(), null, null, null, null, null);
    }

    static DeckSummary fromInput(final DeckValidator.DeckInput input) {
        return new DeckSummary(input.path().toString(), input.sha256(), input.name(),
                input.mainCardCount(), input.sideboardCardCount(), null);
    }

    public String path() {
        return path;
    }

    public String sha256() {
        return sha256;
    }

    public String name() {
        return name;
    }

    public Integer mainCardCount() {
        return mainCardCount;
    }

    public Integer sideboardCardCount() {
        return sideboardCardCount;
    }

    public List<String> commanders() {
        return commanders;
    }

    public Map<String, Object> toJsonMap() {
        final Map<String, Object> out = new LinkedHashMap<>();
        out.put("path", path);
        out.put("sha256", sha256);
        out.put("name", name);
        out.put("main_card_count", mainCardCount);
        out.put("sideboard_card_count", sideboardCardCount);
        out.put("commanders", commanders);
        return out;
    }
}
