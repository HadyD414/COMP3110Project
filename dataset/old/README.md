# COMP 3110 Project (Tracking Lines Across File Versions)
A Java tool that when given two versions of a file, it can find which line in the old version corresponds to which line in the new version. Using the LHDiff technique (Asaduzzaman et al., ICSM 2013), with our changes and improvements.

## Requirements:
- Java 17 or newer
- No external libraries

## How to compile:
From the project folder:

    javac -d out src/*.java

## How to run the line tracker:

    java -cp out LHDiff <old file> <new file>

Example:

    java -cp out LHDiff dataset/old/eclipseTest/ArrayReference_1.java dataset/old/eclipseTest/ArrayReference_2.java

Output (one line numbers, -1 means the line was deleted):

    Old file line  New file line
    165            163
    168            -1
    2              2,3,4   (line was split into several new lines)

## How to run the checker (evaluation):
Run on a whole dataset folder:

    java -cp out Checker dataset/old
    java -cp out Checker dataset/new

Run on one test and see every wrong line:

    java -cp out Checker dataset/old/eclipseTest/ArrayReference.xml

## How to run in IntelliJ:
Open LHDiff or Checker, click the green run arrow next to the class name, choose Modify Run Configuration, put the arguments in Program arguments, then run.

## Project files:
- src/Preprocessor.java: Step 1, makes lines lowercase and removes extra spaces
- src/UnchangedLines.java: Step 2, finds lines that did not change (like Unix diff)
- src/CandidateFinder.java: Step 3, uses simhash to find the 15 best possible matches for each line
- src/SplitDetector.java: Step 5, finds lines that were split into several lines or merged into one
- src/ConflictResolver.java: Step 4, scores the possible matches and picks the best one
- src/Similarity.java: Tools to compare lines (Levenshtein, cosine similarity, simhash)
- src/MatchState.java: Data shared by all the steps
- src/LHDiff.java: Runs all the steps and prints the result
- src/Checker.java: Compares our results to the correct answers in the XML files
- dataset/old: Dataset given by the professor
- dataset/new: Our new dataset (file pairs and XML answers)
- results: Checker outputs and the threshold experiment

## Dataset format:
Each test has 3 files: Name_1.java (old version), Name_2.java (new version), and Name.xml (correct answers).

Example from an XML file:

    <LOCATION ORIG="165" NEW="163" />   old line 165 is new line 163
    <LOCATION ORIG="168" NEW="-1" />    old line 168 was deleted

## Results:
- Provided dataset: 245 out of 286 correct (85.66%)
- New dataset: 86 out of 90 correct (95.56%)
- Combined: 331 out of 376 correct (88.03%)

The full outputs are in the results folder.

## Our changes compared to the original LHDiff:
- Merge detection: also finds several old lines that were combined into one new line
- Split detection runs before the final matching, so a split line is not matched to only one of its pieces
- Tuned threshold: we tested thresholds from 0.40 to 0.65 and picked 0.60 because it gave the best accuracy (see results/threshold_experiment.txt)

## References:
- M. Asaduzzaman, C. K. Roy, K. A. Schneider, M. Di Penta, "LHDiff: A Language-Independent Hybrid Approach for Tracking Source Code Lines," ICSM 2013.
