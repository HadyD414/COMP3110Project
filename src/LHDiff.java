import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

//Part 1 (Line tracker, reads an old and new file and prints which old line went to which new line
public class LHDiff {
    //Runs all 5 steps and returns the answer (line numbers start at 0 here)
    public static Map<Integer, List<Integer>> map(List<String> oldRaw, List<String> newRaw) {

        //Step 1 (Clean both files)
        MatchState s = new MatchState(Preprocessor.cleanAllLines(oldRaw), Preprocessor.cleanAllLines(newRaw));

        //Step 2 (Match the lines that didn't change)
        UnchangedLines.run(s);

        //Only run the other steps if there are still lines left to match
        if (!s.left.isEmpty() && !s.right.isEmpty()) {

            //Step 3 (Find the 15 best choices for each unmatched old line)
            Map<Integer, List<Integer>> candidates = CandidateFinder.run(s);

            //Step 5 (Find splits and merges (runs before step 4 on purpose)
            SplitDetector.run(s);

            //Step 4 (Pick the final match for each line)
            ConflictResolver.run(s, candidates);
        }
        return s.mapping;
    }

    //Reads a file into a list of lines
    //ISO_8859_1 is used so old files with weird characters don't crash the program
    public static List<String> readLines(String path) throws IOException {
        return Files.readAllLines(Path.of(path), StandardCharsets.ISO_8859_1);
    }

    public static void main(String[] args) throws IOException {
        //Need at least the two file names
        if (args.length < 2) {
            System.out.println("Usage: java LHDiff <old file> <new file> [--all]");
            return;
        }
        boolean showDeleted = args.length > 2 && args[2].equals("--all");

        List<String> oldLines = readLines(args[0]);
        List<String> newLines = readLines(args[1]);
        Map<Integer, List<Integer>> mapping = map(oldLines, newLines);

        //Print every old line, adding 1 so line numbers start at 1 like normal
        for (int i = 0; i < oldLines.size(); i++) {
            if (mapping.containsKey(i)) {
                //Join the new lines with commas (for splits like 40-20,21,22)
                StringJoiner news = new StringJoiner(",");
                for (int j : mapping.get(i)) {
                    news.add(String.valueOf(j + 1));
                }
                System.out.println((i + 1) + "-" + news);
            } else if (showDeleted) {
                //No match means the line was deleted, -1 is the same as the dataset uses
                System.out.println((i + 1) + "--1");
            }
        }
    }
}