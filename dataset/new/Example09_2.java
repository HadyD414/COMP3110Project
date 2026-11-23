import java.util.LinkedList;
import java.util.List;

class Example09 {
    static int sumValues() {
        List<Integer> values = new LinkedList<>();
        values.add(3);
        values.add(8);
        int total = 0;
        for (int value : values) {
            total += value;
        }
        return total;
    }

    public static void main(String[] args) {
        System.out.println(sumValues());
    }
}
