class Example02 {
    static double calculateTax(double price) {
        double tax = price * 0.13;
        return tax;
    }

    public static void main(String[] args) {
        double amount = calculateTax(100.0);
        System.out.println(amount);
    }
}
