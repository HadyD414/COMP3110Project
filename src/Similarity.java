import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

//Tools that measure how similar two lines are (steps 3,4, and 5 use it)
public class Similarity {

    //How many lines above and below a line count as its "context"
    public static final int CONTEXT_SIZE = 4;

    //Pattern that grabs whole words or single symbols like + = ; )
    private static final Pattern TOKEN = Pattern.compile("\\w+|[^\\w\\s]");

    //Split a line into words and symbols
    public static List<String> tokenize(String text) {
        List<String> tokens = new ArrayList<>();
        Matcher m = TOKEN.matcher(text);
        while (m.find()) {
            tokens.add(m.group());
        }
        return tokens;
    }

    //Gets all the words from the 4 lines above and 4 lines below a line (skips blank lines)
    public static List<String> contextTokens(List<String> lines, int idx) {
        List<String> tokens = new ArrayList<>();
        int start = Math.max(0, idx - CONTEXT_SIZE);
        int end = Math.min(lines.size() - 1, idx + CONTEXT_SIZE);
        for (int k = start; k <= end; k++) {
            if (k != idx && !lines.get(k).isEmpty()) {
                tokens.addAll(tokenize(lines.get(k)));
            }
        }
        return tokens;
    }

    //Counts how many letter changes it takes to turn line a into line b
    public static int levenshtein(String a, String b) {
        int[] prev = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            prev[j] = j;
        }

        for (int i = 1; i <= a.length(); i++) {
            int[] cur = new int[b.length() + 1];
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                //0 if the letters are the same, 1 if we need to swap one
                int cost = (a.charAt(i - 1) == b.charAt(j - 1)) ? 0 : 1;
                //Take the cheapest option (Delete/Add/Swap letter)
                cur[j] = Math.min(Math.min(prev[j] + 1, cur[j-1] + 1), prev[j-1] + cost);
            }
            prev = cur;
        }
        return prev[b.length()];
    }

    //Turns the Levenshtein count into a score from 0 to 1 (1 means identical lines)
    public static double contentSimilarity(String a, String b) {
        if (a.isEmpty() && b.isEmpty()) {
            return 1.0;
        }
        return 1.0 - (double) levenshtein(a,b) / Math.max(a.length(), b.length());
    }

    //Counts how many times each word shows up
    public static Map<String, Integer> countWords(List<String> tokens) {
        Map<String, Integer> counts = new HashMap<>();
        for (String t: tokens) {
            counts.merge(t,1, Integer::sum);
        }
        return counts;
    }

    //Compares two word counts and gives a score from 0 to 1 (1 means the same words)
    //To check if the lines around two lines look alike
    public static double cosine(Map<String, Integer> a, Map<String, Integer> b) {
        if (a.isEmpty() || b.isEmpty()) {
            return 0.0;
        }
        double dot = 0, sizeA = 0, sizeB = 0;
        for (Map.Entry<String, Integer> e : a.entrySet()) {
            Integer other = b.get(e.getKey());
            if (other != null) {
                //Word is in both, so it adds to the score
                dot += e.getValue() * other;
            }
            sizeA += e.getValue() * e.getValue();
        }
        for (int v: b.values()) {
            sizeB += v * v;
        }
        return dot / (Math.sqrt(sizeA) * Math.sqrt(sizeB));
    }

    //Makes a 64 bit fingerprint of a list of words (similar words have similar fingerprints)
    //Faster than Lavenshtein, helps narrow down choices first
    public static long simhash(List<String> tokens) {
        if (tokens.isEmpty()) {
            return 0L;
        }
        //Each word votes on each of the 64 bits (+1 if its hash has a 1 there, -1 if it has a 0)
        int[] votes = new int[64];
        for (String t: tokens) {
            long h = hash64(t);
            for (int bit = 0; bit < 64; bit++) {
                votes[bit] += ((h >>> bit) & 1L) == 1L ? 1 : -1;
            }
        }
        //A bit becomes 1 if more votes yes than no
        long result = 0L;
        for (int bit = 0; bit < 64; bit++) {
            if (votes[bit] > 0) {
                result |= (1L << bit);
            }
        }
        return result;
    }
    //Turns one word into a 64 bit number (hash called FNV-1a)
    private static long hash64(String s) {
        long h = 0xcbf29ce484222325L;
        for (int i = 0; i < s.length(); i++) {
            h ^= s.charAt(i);
            h *= 0x100000001b3L;
        }
        return h;
    }

    //Compares two fingerprints and gives a score from 0 to 1 (1 means all 64 bits match)
    //Counts how many bits are different
    public static double simhashSimilarity(long a, long b) {
        return 1.0 - Long.bitCount(a^b) / 64.0;
    }

}
