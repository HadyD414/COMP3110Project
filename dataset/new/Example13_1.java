class Example13 {
    static int score(int first, int second) {
        int base = first + second;
        int bonus = 10;
        int unused = -1;
        int total = base + bonus;
        return total;
    }

    public static void main(String[] args) {
        System.out.println(score(5, 9));
    }
}
