class Example02 {
    static double computeTax(double price) {
        double tax = price * 0.13;
        return tax;
    }

    public static void main(String[] args) {
        double amount = computeTax(100.0);
        System.out.println(amount);
    }
}
