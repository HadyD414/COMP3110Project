import java.util.TreeMap;
import java.util.Map;

class Example10 {
    static int lookup() {
        Map<String, Integer> scores = new TreeMap<>();
        scores.put("Ada", 95);
        scores.put("Ben", 86);
        int result = scores.get("Ada");
        return result;
    }

    public static void main(String[] args) {
        System.out.println(lookup());
    }
}
