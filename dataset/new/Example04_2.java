class Example04 {
    static int cube(int y) {
        return y * y * y;
    }

    static int square(int x) {
        return x * x;
    }

    public static void main(String[] args) {
        System.out.println(square(3) + cube(2));
    }
}
