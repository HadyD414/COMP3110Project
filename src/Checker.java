import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

// Evaluates LHDiff line mappings against XML ground truth and reports accuracy.
public class Checker {

    // Possible results when one predicted mapping is compared with the XML answer.
    private enum Outcome { CORRECT, CHANGE, SPURIOUS, ELIMINATE }

    // Stores the number of correct mappings and each type of mismatch.
    private static final class Score {

        int correct;
        int change;
        int spurious;
        int eliminate;
        int splitOverlap;

        // Add one mapping result to the score, noting any potential line split.
        void record(Outcome outcome, boolean overlap) {

            switch (outcome) {

                case CORRECT:   correct++; break;
                case CHANGE:    change++; break;
                case SPURIOUS:  spurious++; break;
                case ELIMINATE: eliminate++; break;
            }

            // SPLIT_OVERLAP is a detail of CHANGE, not another counted mistake.
            if (overlap) splitOverlap++;
        }

        // Combine the results of another file/version into this score.
        void add(Score other) {

            correct += other.correct;
            change += other.change;
            spurious += other.spurious;
            eliminate += other.eliminate;
            splitOverlap += other.splitOverlap;
        }

        // Return the total number of incorrectly mapped XML locations.
        int wrong() { return change + spurious + eliminate; }
        // Return the number of XML locations included in the evaluation.
        int total() { return correct + wrong(); }
        // Calculate the percentage of mappings that match the XML exactly.
        double percentCorrect() {

            return total() == 0 ? 0.0 : 100.0 * correct / total();
        }
    }

    // Choose between evaluating a dataset folder or a single XML version.
    public static void main(String[] args) {

        if (args.length < 1 || args.length > 2 || args[0].startsWith("--")) {

            printUsage();
            return;
        }

        try {

            Path target = Path.of(args[0]).toAbsolutePath().normalize();
            if (Files.isDirectory(target)) {

                if (args.length != 1) {

                    throw new IllegalArgumentException("A version number can only be used with a single XML file.");
                }

                checkFolder(target);

            } else if (Files.isRegularFile(target) && isXml(target)) {

                int version = args.length == 2 ? Integer.parseInt(args[1]) : 2;
                if (version < 2) {

                    throw new IllegalArgumentException("Version must be 2 or greater.");
                }

                checkSingle(target, version);
            } else {

                throw new IOException("Not an existing dataset directory or XML file: " + target);
            }

        }

        catch (Exception ex) {

            System.err.println("ERROR: " + ex.getMessage());
            printUsage();
            System.exit(1);
        }
    }

    // Show the supported command-line arguments and example commands.
    private static void printUsage() {

        System.out.println("Usage (from the repository root):");
        System.out.println("  java -cp src Checker <dataset-directory>");
        System.out.println("  java -cp src Checker <test.xml> [version]");
        System.out.println("Examples:");
        System.out.println("  java -cp src Checker \"D:\\datasets\\my_tests\"");
        System.out.println("  java -cp src Checker \"D:\\datasets\\my_tests\\Sample.xml\" 3");
        System.out.println("Files: Sample.xml, Sample_1.java, Sample_2.java, ...");
        System.out.println("The dataset must be extracted; ZIP reading is not supported.");
    }

    // Evaluate every checked XML version in a directory and its subdirectories.
    private static void checkFolder(Path directory) throws Exception {
        
        List<Path> xmlFiles = new ArrayList<>();

        // Walk the folder tree and collect XML files in a predictable order.
        try (Stream<Path> paths = Files.walk(directory)) {

            paths.filter(Files::isRegularFile)
                 .filter(Checker::isXml)
                 .sorted(Comparator.comparing(Path::toString))
                 .forEach(xmlFiles::add);
        }

        if (xmlFiles.isEmpty()) {

            System.out.println("No XML files found under: " + directory);
            return;
        }

        Score overall = new Score();
        int evaluated = 0;
        int skipped = 0;

        for (Path xml : xmlFiles) {

            try {

                Document document = parseXml(xml);
                String base = baseName(xml);

                for (Element version : versions(document)) {

                    String numberText = version.getAttribute("NUMBER");
                    try {

                        int number = Integer.parseInt(numberText);
                        // Version 1 is always the original file, not a comparison target.
                        if (number <= 1) continue;
                        // Do not score versions that were not marked as verified.
                        if (!"TRUE".equalsIgnoreCase(version.getAttribute("CHECKED"))) {

                            skipped++;
                            System.out.printf("SKIPPED %s (v%d): CHECKED != TRUE%n", xml, number);
                            continue;
                        }

                        // Only add a version to the overall report after it was evaluated.
                        Score score = checkVersion(xml.getParent(), base, version, false);
                        if (score.total() == 0) {

                            skipped++;
                            System.out.printf("SKIPPED %s (v%d): no LOCATION entries%n", xml, number);
                            continue;
                        }

                        printCompact(base + " (v1 -> v" + number + ")", score);
                        overall.add(score);
                        evaluated++;
                    }

                    catch (Exception ex) {

                        skipped++;
                        System.out.printf("SKIPPED %s (v%s): %s%n", xml, numberText, ex.getMessage());
                    }
                }
            }

            catch (Exception ex) {

                skipped++;
                System.out.printf("SKIPPED %s: %s%n", xml, ex.getMessage());
            }
        }

        System.out.println("----------------------------------------");
        System.out.printf("DATASET RESULTS: %d comparisons evaluated, %d skipped%n", evaluated, skipped);
        printDetailed(overall);

        if (overall.total() == 0) {

            System.out.println("No mappings scored. Check XML content and _N.java filenames.");
        }
    }

    // Evaluate one specified XML version and print individual mismatches.
    private static void checkSingle(Path xml, int number) throws Exception {

        Document document = parseXml(xml);
        Element version = findVersion(document, number);

        if (version == null) {

            throw new IOException("VERSION " + number + " not found in " + xml);
        }

        if (!"TRUE".equalsIgnoreCase(version.getAttribute("CHECKED"))) {

            throw new IOException("VERSION " + number + " is not CHECKED=TRUE");
        }

        Score score = checkVersion(xml.getParent(), baseName(xml), version, true);
        printCompact(baseName(xml) + " (v1 -> v" + number + ")", score);
        System.out.println("----------------------------------------");
        printDetailed(score);
    }

    // Run LHDiff on version 1 and a target version, then score the XML LOCATION entries.
    private static Score checkVersion(Path directory, String base, Element version, boolean showMistakes) throws Exception {

        int number = Integer.parseInt(version.getAttribute("NUMBER"));
        Path oldFile = directory.resolve(base + "_1.java");
        Path newFile = directory.resolve(base + "_" + number + ".java");
        if (!Files.isRegularFile(oldFile) || !Files.isRegularFile(newFile)) {

            throw new IOException("Missing " + oldFile.getFileName() + " or " + newFile.getFileName());
        }

        // Use the same file encoding as LHDiff when reading the Java source files.
        List<String> oldLines = Files.readAllLines(oldFile, StandardCharsets.ISO_8859_1);
        List<String> newLines = Files.readAllLines(newFile, StandardCharsets.ISO_8859_1);
        Map<Integer, List<Integer>> prediction = LHDiff.map(oldLines, newLines);

        Score result = new Score();
        // Only XML-listed target lines are scored, not every line in the Java files.
        NodeList locations = version.getElementsByTagName("LOCATION");

        for (int i = 0; i < locations.getLength(); i++) {

            Element loc = (Element) locations.item(i);
            int original = Integer.parseInt(loc.getAttribute("ORIG"));
            int expected = Integer.parseInt(loc.getAttribute("NEW"));

            if (original < 1 || original > oldLines.size() || (expected != -1 && (expected < 1 || expected > newLines.size()))) {

                throw new IOException("Invalid XML mapping " + original + " -> " + expected + " in " + base + ".xml");
            }

            // XML line numbers start at 1; LHDiff line numbers start at 0.
            List<Integer> actual = prediction.get(original - 1); 
            Outcome outcome = classify(expected, actual);
            // Flag a multi-line prediction that contains the expected destination.
            boolean splitOverlap = outcome == Outcome.CHANGE 
                         && expected > 0 && actual != null
                         && actual.size() > 1 
                         && actual.contains(expected - 1);
            result.record(outcome, splitOverlap);

            if (showMistakes && outcome != Outcome.CORRECT) {

                System.out.printf("  %-9s old line %d: expected %d, predicted %s%s%n",
                     outcome, original, expected, readable(actual),
                     splitOverlap ? " [SPLIT_OVERLAP: expected line is included]" : "");

            }
        }
        return result;
    }

    // Classify one mapping as correct, changed, spurious, or eliminated.
    private static Outcome classify(int expected, List<Integer> actual) {

        boolean hasPrediction = actual != null && !actual.isEmpty();

        // -1 in the XML means that the old line has no corresponding new line.
        if (expected == -1) {
            return hasPrediction ? Outcome.SPURIOUS : Outcome.CORRECT;
        }

        if (!hasPrediction) return Outcome.ELIMINATE;

        // Strict matching requires exactly one predicted destination: the expected line.
        if (actual.size() == 1 && actual.get(0) == expected - 1) {
            return Outcome.CORRECT;
        }

        return Outcome.CHANGE;
    }

    // Return true if a file path has an XML extension (case-insensitive).
    private static boolean isXml(Path path) {

        return path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".xml");
    }

    // Remove the .xml suffix to locate matching _1.java and _N.java files.
    private static String baseName(Path xml) {

        String filename = xml.getFileName().toString();
        return filename.substring(0, filename.length() - 4);
    }

    // Extract XML VERSION elements and sort them by version number.
    private static List<Element> versions(Document doc) {

        List<Element> list = new ArrayList<>();
        NodeList nodes = doc.getElementsByTagName("VERSION");

        for (int i = 0; i < nodes.getLength(); i++) {

            list.add((Element) nodes.item(i));
        }

        list.sort(Comparator.comparingInt(v -> Integer.parseInt(v.getAttribute("NUMBER"))));
        return list;
    }

    // Find the XML VERSION element matching the requested version number.
    private static Element findVersion(Document doc, int wanted) {

        for (Element version : versions(doc)) {

            if (wanted == Integer.parseInt(version.getAttribute("NUMBER"))) {

                return version;
            }
        }

        return null;
    }

    // Parse a trusted dataset XML file into a DOM document.
    private static Document parseXml(Path file) throws Exception {

        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        return factory.newDocumentBuilder().parse(file.toFile());
    }

    // Format zero-based predicted lines as user-facing one-based line numbers.
    private static String readable(List<Integer> values) {

        if (values == null || values.isEmpty()) return "-1";
        List<String> result = new ArrayList<>();
        for (int value : values) result.add(Integer.toString(value + 1));
        return String.join(",", result);
    }

    // Print a one-line summary for one file/version comparison.
    private static void printCompact(String test, Score score) {

        System.out.printf(Locale.ROOT, "%s: %d/%d correct (%.2f%%) | CHANGE=%d SPURIOUS=%d ELIMINATE=%d%s%n",
                test, score.correct, score.total(), score.percentCorrect(), score.change, score.spurious, score.eliminate,
                score.splitOverlap > 0 ? " SPLIT_OVERLAP=" + score.splitOverlap : "");
    }

    // Print a breakdown of correct mappings, error categories, and accuracy.
    private static void printDetailed(Score score) {

        System.out.printf(Locale.ROOT, "CORRECT:       %d%n", score.correct);
        System.out.printf(Locale.ROOT, "CHANGE:        %d%n", score.change);
        System.out.printf(Locale.ROOT, "SPURIOUS:      %d%n", score.spurious);
        System.out.printf(Locale.ROOT, "ELIMINATE:     %d%n", score.eliminate);
        System.out.printf(Locale.ROOT, "IDSWRONG:      %d%n", score.wrong());
        System.out.printf(Locale.ROOT, "TOTAL:         %d%n", score.total());
        System.out.printf(Locale.ROOT, "%%Correct:      %.2f%%%n", score.percentCorrect());
        System.out.printf(Locale.ROOT, "SPLIT_OVERLAP: %d (included in CHANGE; review XML split policy)%n", score.splitOverlap);
    }

}
