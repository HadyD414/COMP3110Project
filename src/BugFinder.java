import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// SZZ-style bug finder using Git history and LHDiff
public class BugFinder {

    // Match whole words in commit titles, ignoring case
    private static final Pattern FIX = Pattern.compile("(?i)\\b(fix|fixed|fixes|bugfix)\\b");

    // In a diff header like "@@ -4,3 +6,2 @@", group 1 captures the old start line (4)
    private static final Pattern HUNK = Pattern.compile("^@@ -(\\d+).*");

    // Find possible fixes and report which commits may have introduced the removed code
    public static void main(String[] args) throws Exception {

        if (args.length != 1) {
            System.out.println("Usage: java -cp src BugFinder <repository-folder>");
            return;
        }

        Path repo = Path.of(args[0]);

        int fixCount = 0;
        int checked = 0;
        int found = 0;
        System.out.println("=== Bug Finder ===");
        System.out.println("Repository: " + repo);

        // 1. Read the commit history from HEAD. Each row contains the ID (%H), a tab (%x09) and title (%s)
        String log = git(repo, "log", "--format=%H%x09%s");

        for (String entry : log.split("\\R")) {

            String[] parts = entry.split("\\t", 2);

            if (parts.length != 2) {
                continue;
            }

            String fix = parts[0];
            String message = parts[1];

            if (!FIX.matcher(message).find()) {
                continue;
            }

            // Git lists the commit itself first, followed by its parent IDs
            String history = git(repo, "rev-list", "--parents", "-n", "1", fix).trim();

            String[] commits = history.split(" ");

            if (commits.length < 2) {
                continue; // The initial commit has no parent to compare against
            }

            String parent = commits[1];
            fixCount++;
            System.out.printf("%nFix: %s  %s%n", fix, message);

            // 2. List existing Java files changed by the fix
            String files = git(repo, "diff", "--name-only", "--diff-filter=M", parent, fix, "--", "*.java");

            for (String file : files.split("\\R")) {
                if (file.isBlank()) continue;

                // Omit unchanged context so only removed lines advance the old line number
                int oldLine = -1;

                String diff = git(repo, "diff", "--unified=0", parent, fix, "--", file);

                for (String row : diff.split("\\R")) {

                    Matcher header = HUNK.matcher(row);

                    if (header.matches()) {

                        oldLine = Integer.parseInt(header.group(1));

                    } else if (oldLine >= 0 && row.startsWith("-") && !row.startsWith("---")) {

                        String code = row.substring(1).trim();

                        if (!code.isEmpty() && !code.startsWith("//") && !code.equals("}")) {

                            checked++;

                            // 3. Git counts from 1, while LHDiff indexes lines from 0
                            String candidate = trace(repo, file, parent, oldLine - 1);

                            System.out.printf("  %s:%d  %s%n", file, oldLine, code);

                            if (candidate == null) {
                                System.out.println("    Candidate: unknown (ambiguous mapping)");
                            } else {

                                found++;

                                // Read just the candidate's title, without its diff
                                String title = git(repo, "show", "-s", "--format=%s", candidate).trim();
                                System.out.printf("    Candidate: %s  %s%n", candidate.substring(0, 7), title);
                            }
                        }

                        oldLine++;
                    }
                }
            }
        }

        System.out.println("\n=== Summary ===");
        System.out.printf("Fix commits: %d | Checked lines: %d | Candidates: %d%n", fixCount, checked, found);
    }

    // Follow a line backward until we find the commit that added or last changed it
    private static String trace(Path repo, String file, String revision, int line) throws Exception {

        // Start before the fix and follow the first parent at each merge
        String log = git(repo, "log", "--first-parent", "--format=%H", revision, "--", file);

        List<String> commits = new ArrayList<>();

        for (String commit : log.split("\\R")) {

            if (!commit.isBlank()) {
                commits.add(commit);
            }
        }

        if (commits.isEmpty()) return null;

        List<String> newer = source(repo, commits.get(0), file);

        for (int i = 1; i < commits.size(); i++) {

            String newerCommit = commits.get(i - 1);
            List<String> older = source(repo, commits.get(i), file);
            Map<Integer, List<Integer>> mapping = LHDiff.map(older, newer);

            // LHDiff maps old lines to new lines. Search backward for the old index
            int previousLine = -1;

            for (int oldIndex : mapping.keySet()) {

                List<Integer> newLines = mapping.get(oldIndex);

                if (newLines.contains(line)) {

                    if (previousLine != -1) {
                        return null; // Two old lines match, so the source is ambiguous
                    }

                    previousLine = oldIndex;
                }
            }

            // No older match means the newer commit may have added the line
            if (previousLine == -1) {
                return newerCommit;
            }

            String oldCode = older.get(previousLine).trim();
            String newCode = newer.get(line).trim();

            if (!oldCode.equals(newCode)) {
                return newerCommit;
            }

            // The code stayed the same, but its line number may have changed
            line = previousLine;
            newer = older;
        }

        // The line was present in the earliest version we could trace
        return commits.get(commits.size() - 1);
    }

    // Read a file from a past commit without changing the working directory
    private static List<String> source(Path repo, String commit, String file) throws Exception {

        String text = git(repo, "show", commit + ":" + file);
        return new ArrayList<>(text.lines().toList());
    }

    // Run Git in the selected folder and return its output
    private static String git(Path repo, String... args) throws Exception {

        List<String> command = new ArrayList<>(List.of("git", "-C", repo.toString()));
        command.addAll(Arrays.asList(args));

        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        byte[] bytes = process.getInputStream().readAllBytes();
        String output = new String(bytes);

        if (process.waitFor() != 0) {
            throw new IOException("Git error: " + output.trim());
        }

        return output;
    }
}
