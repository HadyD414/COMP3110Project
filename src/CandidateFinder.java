import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

//Step 3 (For each unmatched old line, finds the 15 new lines that look most likely to match)
//Uses simhash, and step 4 checks all 15 carefully
public class CandidateFinder {

    //How many choices to keep for each old line
    public static final int K = 15;

    //How much the line itself counts vs the lines around it
    public static final double CONTENT_WEIGHT = 0.6;
    public static final double CONTEXT_WEIGHT = 0.4;

    //Returns a list of the best 15 new lines for each old line
    public static Map<Integer, List<Integer>> run(MatchState s) {

        //Make 2 fingerprints for every unmatched old line (one for the line, one for the lines around it)
        Map<Integer, long[]> leftPrints = new HashMap<>();
        for (int i : s.left) {
            long content = Similarity.simhash(Similarity.tokenize(s.oldLines.get(i)));
            long context = Similarity.simhash(Similarity.contextTokens(s.oldLines, i));
            leftPrints.put(i, new long[] { content, context });
        }

        //Same thing for every unmatched new line
        Map<Integer, long[]> rightPrints = new HashMap<>();
        for (int j : s.right) {
            long content = Similarity.simhash(Similarity.tokenize(s.newLines.get(j)));
            long context = Similarity.simhash(Similarity.contextTokens(s.newLines, j));
            rightPrints.put(j, new long[] { content, context });
        }
        Map<Integer, List<Integer>> candidates = new HashMap<>();

        for (int i : s.left) {
            //Score every new line against this old line, each entry is [score, new line number]
            List<double[]> scored = new ArrayList<>();
            for (int j : s.right) {
                double content = Similarity.simhashSimilarity(leftPrints.get(i)[0], rightPrints.get(j)[0]);
                double context = Similarity.simhashSimilarity(leftPrints.get(i)[1], rightPrints.get(j)[1]);
                double score = CONTENT_WEIGHT * content + CONTEXT_WEIGHT * context;
                scored.add(new double[] { score, j });
            }
            //Sort so the highest scores come first
            scored.sort((a, b) -> Double.compare(b[0], a[0]));

            //Keep only the top 15 (or fewer if there aren't 15 new lines)
            List<Integer> best = new ArrayList<>();
            for (int k = 0; k < Math.min(K, scored.size()); k++) {
                best.add((int) scored.get(k)[1]);
            }
            candidates.put(i, best);
        }
        return candidates;
    }
}
