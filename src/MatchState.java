import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

//Data shared that every step will read and save
//Line numbers start at 0, we add 1 only when printing
public class MatchState {

    //The old and new file lines after lowercase and extra spaces removed
    public List<String> oldLines;
    public List<String> newLines;

    //Final answer (Which old line went to which new line/lines
    public Map<Integer, List<Integer>> mapping = new TreeMap<>();

    //Old lines that don't have a match yet
    public List<Integer> left = new ArrayList<>();

    //New lines that don't have a match yet
    public List<Integer> right = new ArrayList<>();

    //Saves the two files so every step can use them
    public MatchState(List<String> oldLines, List<String> newLines) {
        this.oldLines = oldLines;
        this.newLines = newLines;
    }

    //Saves a match, then removes both lines from the "no match yet" lists
    public void match(int oldLine, List<Integer> newLinesMatched) {
        mapping.put(oldLine, new ArrayList<>(newLinesMatched));
        left.remove(Integer.valueOf(oldLine));
        right.removeAll(newLinesMatched);
    }
}
