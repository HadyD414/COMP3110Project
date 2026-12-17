import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

//Step 4 (Checks each old line's 15 choices carefully and picks the best match
//If two old lines want the same new line, whichever has a higher score gets it
public class ConflictResolver {

    //A match needs a score of at least 0.60, lower score counts as deleted
    //We tested 0.40 to 0.65 and 0.60 gave the best accuracy on the database provided
    public static final double THRESHOLD = 0.60;
    public static void run(MatchState s, Map<Integer, List<Integer>> candidates) {

        //Every possible match that scores high enough, each entry is [score, old line, new line]
        List<double[]> pairs = new ArrayList<>();

        for (int i : s.left) {
            //Count the words in the lines around this old line (used for the context score)
            Map<String, Integer> leftContext = Similarity.countWords(Similarity.contextTokens(s.oldLines, i));

            for (int j : candidates.getOrDefault(i, List.of())) {
                //Skip new lines that step 5 already used for a split
                if (!s.right.contains(j)) {
                    continue;
                }

                //Real score this time (Levenshtein on the line + cosine on the lines around it)
                double content = Similarity.contentSimilarity(s.oldLines.get(i), s.newLines.get(j));
                Map<String, Integer> rightContext = Similarity.countWords(Similarity.contextTokens(s.newLines, j));
                double context = Similarity.cosine(leftContext, rightContext);
                double score = CandidateFinder.CONTENT_WEIGHT * content + CandidateFinder.CONTEXT_WEIGHT * context;

                //Only keep it if it's good enough
                if (score >= THRESHOLD) {
                    pairs.add(new double[] { score, i, j });
                }
            }
        }

        //Sort so the best scores come first
        pairs.sort((a, b) -> Double.compare(b[0], a[0]));

        //Go down the list and accept a match only if neither line has been used yet
        Set<Integer> usedOld = new HashSet<>();
        Set<Integer> usedNew = new HashSet<>();
        for (double[] p : pairs) {
            int i = (int) p[1];
            int j = (int) p[2];
            if (!usedOld.contains(i) && !usedNew.contains(j)) {
                usedOld.add(i);
                usedNew.add(j);
                s.match(i, List.of(j));
            }
        }
    }
}