class Example11 {
    static int calculate(int input) {
        int adjusted = transform(input);
        return adjusted;
    }

    static int transform(int input) {
        int doubled = input * 2;
        int adjusted = doubled + 3;
        return adjusted;
    }

    public static void main(String[] args) {
        System.out.println(calculate(5));
    }
}
