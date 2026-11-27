import java.util.ArrayList;
import java.util.List;

//First step (Clean each line so small differences don't matter
public class Preprocessor {
    //Cleans one line (Turns extra spices into one space, trims the ends, and makes it lowercase
    public static String cleanLine(String line) {
        return line.replaceAll("\\s+", " ").trim().toLowerCase();
    }

    //Cleans every line in a file and returns the cleaned list
    public static List<String> cleanAllLines(List<String> lines) {
        List<String> result = new ArrayList<>();
        for (String line : lines) {
            result.add(cleanLine(line));
        }
        return result;
    }
}
