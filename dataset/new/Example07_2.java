class Example07 {
    static int normalizePositive(int value) {
        int output = value;
        if (output < 0) {
            output = Math.abs(output);
        }
        return output;
    }

    public static void main(String[] args) {
        System.out.println(normalizePositive(-4));
    }
}
