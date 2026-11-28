package ai.gsmc.fundamentals.storage;

/** Energy as an engineer writes it, in watt-hours and their thousands, and power in watts and their thousands. */
public final class Units {

    private Units() {}

    public static String energy(double joules) {
        return scaled(joules / 3600, "Wh");
    }

    public static String power(double watts) {
        return scaled(watts, "W");
    }

    static String scaled(double value, String unit) {
        String[] prefixes = {"", "k", "M", "G"};
        int i = 0;
        while (Math.abs(value) >= 1000 && i < prefixes.length - 1) {
            value /= 1000;
            i++;
        }
        String number = Math.abs(value) >= 100 || i == 0 && Math.abs(value) >= 10 ? String.format("%.0f", value) : String.format("%.3g", value);
        return number + " " + prefixes[i] + unit;
    }
}
