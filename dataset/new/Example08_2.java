class Example08 {
    static int clamp(int number) {
        int result = number;
        result = Math.max(0, result);
        return result;
    }

    public static void main(String[] args) {
        System.out.println(clamp(-7));
    }
}
