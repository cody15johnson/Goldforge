package goldforge.worker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Structured result of one completed headless game.
 */
record GameRunReport(String classification, Integer winnerIndex, String winnerName, boolean draw,
                     String winCondition, int turnCount, int lifeDelta, int startingLife,
                     List<String> playerOutcomes, long playDurationMs) {
    GameRunReport {
        if (!"WIN".equals(classification) && !"DRAW".equals(classification)) {
            throw new IllegalArgumentException("classification must be WIN or DRAW: " + classification);
        }
        playerOutcomes = Collections.unmodifiableList(new ArrayList<>(playerOutcomes));
    }

    Map<String, Object> toJsonMap() {
        final Map<String, Object> out = new LinkedHashMap<>();
        out.put("completion_status", "COMPLETED");
        out.put("classification", classification);
        out.put("draw", draw);
        final Map<String, Object> winner = new LinkedHashMap<>();
        if (winnerIndex != null) {
            winner.put("player_index", winnerIndex);
            winner.put("player_name", winnerName);
        }
        out.put("winner", winnerIndex == null ? null : winner);
        out.put("win_condition", winCondition);
        out.put("turn_count", turnCount);
        out.put("life_delta", lifeDelta);
        out.put("starting_life", startingLife);
        out.put("player_outcomes", playerOutcomes);
        out.put("play_duration_ms", playDurationMs);
        return out;
    }
}
