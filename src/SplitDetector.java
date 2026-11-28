import java.util.ArrayList;
import java.util.List;

//Step 5 (Finds lines that were split into several lines, or several lines that were merged into one)
//Runs before step 4 picks its final matches
public class SplitDetector {
    //Glued lines must be at least this similar (0.8 = 80%) to count as a split or merge
    public static final double THRESHOLD = 0.80;

    //The most lines we will glue together
    public static final int MAX_LINES = 8;

    public static void run(MatchState s) {
        //Splits (One old line become several new lines)
        for (int i : new ArrayList<>(s.left)) {
            List<Integer> group = bestGroup(s.oldLines.get(i), s.newLines, s.right);
            if (group != null) {
                s.match(i, group);
            }
        }

        //Merges (Several old lines become one new line)
        for (int j : new ArrayList<>(s.right)) {
            List<Integer> group = bestGroup(s.newLines.get(j), s.oldLines, s.left);
            if (group != null) {
                //Every old line in the group points to the same new line
                for (int i : group) {
                    s.mapping.put(i, new ArrayList<>(List.of(j)));
                    s.left.remove(Integer.valueOf(i));
                }
                s.right.remove(Integer.valueOf(j));
            }
        }
    }
    //Tries gluing lines that are next to each other and returns the group that best matches the target line
    //Returns null if no group is good enough
    private static List<Integer> bestGroup(String target, List<String> lines, List<Integer> free) {

        //First find the best score any single line gets, a group has to beat this
        double bestSingle = 0;
        for (int k : free) {
            bestSingle = Math.max(bestSingle, Similarity.contentSimilarity(target, lines.get(k)));
        }

        List<Integer> bestGroup = null;
        double bestScore = 0;

        //Try starting the group at every unmatched line
        for (int start : free) {
            List<Integer> group = new ArrayList<>(List.of(start));
            String glued = lines.get(start);
            double sim = Similarity.contentSimilarity(target, glued);

            //Keep adding the next line while the similarity goes up
            int next = start + 1;
            while (free.contains(next) && group.size() < MAX_LINES) {
                String tryGlued = Preprocessor.cleanLine(glued + " " + lines.get(next));
                double newSim = Similarity.contentSimilarity(target, tryGlued);

                //Similarity went down, so stop adding lines
                if (newSim <= sim) {
                    break;
                }
                sim = newSim;
                glued = tryGlued;
                group.add(next);
                next++;
            }

            //Keep this group if it has 2+ lines, is above 80%, beats any single line, and beats the best group so far
            if (group.size() > 1 && sim >= THRESHOLD && sim > bestSingle && sim > bestScore) {
                bestScore = sim;
                bestGroup = group;
            }
        }
        return bestGroup;
    }
}



