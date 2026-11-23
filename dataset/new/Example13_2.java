class Example13 {
    static int score(int first, int second) {
        int bonus = 10;
        int base = first + second;
        int result = base + bonus;
        System.out.println("calculated");
        return result;
    }

    public static void main(String[] args) {
        System.out.println(score(5, 9));
    }
}
