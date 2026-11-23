class Example12 {
    static int calculate(int value) {
        int result = triple(value);
        return result;
    }

    static int triple(int input) {
        int multiplied = input * 3;
        return multiplied;
    }

    public static void main(String[] args) {
        System.out.println(calculate(4));
    }
}
