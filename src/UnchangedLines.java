import java.util.ArrayList;
import java.util.List;

//Second step (Finds lines that are exactly the same in both files)
public class UnchangedLines {

    public static void run(MatchState s) {
        List<String> oldL = s.oldLines;
        List<String> newL = s.newLines;
        int n = oldL.size();
        int m = newL.size();

        //Build a table to find the longest list pf lines both files share in the same order
        int[][] table = new int[n+1][m+1];
        for (int i = n - 1; i >= 0; i--) {
            for (int j = m - 1; j >= 0; j--) {
                if (oldL.get(i).equals(newL.get(j))) {
                    //Lines are the same, so add 1 to the count of the lines after them
                    table[i][j] = table[i+1][j+1] + 1;
                } else {
                    //Lines are different, so take the better result of skipping one of them
                    table[i][j] = Math.max(table[i+1][j], table[i][j+1]);
                }
            }
        }

        //Go through the table from the top and save every match we find
        boolean[] newUsed = new boolean[m];
        int i = 0, j = 0;
        while (i < n && j < m) {
            if (oldL.get(i).equals(newL.get(j))) {
                //Same line in both files, save it as a match and move both forward
                s.mapping.put(i, new ArrayList<>(List.of(j)));
                newUsed[j] = true;
                i++;
                j++;
            } else if (table[i+1][j] >= table[i][j+1]) {
                //Skipping the old lines gives more matches, so skip it
                i++;
            } else {
                //Skippning the new lines gives more matches, so skip it
                j++;
            }
        }

        //Old lines with no match go to the left list (blank lines are skipped)
        for (int k = 0; k < n; k++) {
            if (!s.mapping.containsKey(k) && !oldL.get(k).isEmpty()) {
                s.left.add(k);
            }
        }

        //New lines with no match go to the right list (blank lines are skipped)
        for (int k = 0; k < m; k++) {
            if (!newUsed[k] && !newL.get(k).isEmpty()) {
                s.right.add(k);
            }
        }
    }
}
