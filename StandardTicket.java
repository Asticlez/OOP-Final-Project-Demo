import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Regular seat at 250 THB, with an optional discount code. */
public class StandardTicket extends Ticket {
    private static final long serialVersionUID = 1L;

    public static final int SEAT_PRICE = 250;
    public static final String ROWS = "ABCDE";   // front section of the hall
    public static final int SEATS_PER_ROW = 6;
    private static final String DISCOUNT_FILE = "discounts.txt";

    // Code -> percent off, loaded once from discounts.txt when the class is first used.
    private static final Map<String, Integer> DISCOUNTS = loadDiscounts();

    private final String discountCode;

    public StandardTicket(String customerName, String movie, String showtime,
                          List<String> seats, String discountCode) {
        super(customerName, movie, showtime, seats);
        checkSeatSection(getSeats(), ROWS, SEATS_PER_ROW, "Standard");
        validateDiscountCode(discountCode);
        this.discountCode = normalize(discountCode);
    }

    /**
     * Reads lines like "STUDENT,20" from discounts.txt. Blank lines and lines
     * starting with # are skipped. If the file is missing, no codes are accepted.
     */
    private static Map<String, Integer> loadDiscounts() {
        Map<String, Integer> discounts = new LinkedHashMap<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(DISCOUNT_FILE))) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split(",");
                try {
                    if (parts.length != 2) {
                        throw new NumberFormatException();
                    }
                    String code = normalize(parts[0]);
                    int percent = Integer.parseInt(parts[1].trim());
                    if (code.isEmpty() || percent < 1 || percent > 100) {
                        throw new NumberFormatException();
                    }
                    discounts.put(code, percent);
                } catch (NumberFormatException e) {
                    System.out.println(DISCOUNT_FILE + " line " + lineNumber
                            + " skipped (expected CODE,PERCENT): " + line);
                }
            }
        } catch (IOException e) {
            System.out.println("Could not read " + DISCOUNT_FILE + ". No discount codes are available.");
        }
        return discounts;
    }

    /** Text such as "STUDENT 20% off, MEMBER 10% off" for hints and error messages. */
    public static String describeDiscountCodes() {
        if (DISCOUNTS.isEmpty()) {
            return "no discount codes available";
        }
        StringBuilder text = new StringBuilder();
        for (Map.Entry<String, Integer> entry : DISCOUNTS.entrySet()) {
            if (text.length() > 0) text.append(", ");
            text.append(entry.getKey()).append(" ").append(entry.getValue()).append("% off");
        }
        return text.toString();
    }

    /** A blank code means no discount. Any other code must be listed in discounts.txt. */
    public static void validateDiscountCode(String discountCode) {
        String code = normalize(discountCode);
        if (!code.isEmpty() && !DISCOUNTS.containsKey(code)) {
            throw new IllegalArgumentException("Invalid discount code: " + code
                    + "\nValid codes: " + describeDiscountCodes() + ". Or leave it blank.");
        }
    }

    /** Percentage off for a code: 0 for blank, -1 for an unknown code. */
    public static int discountPercent(String discountCode) {
        String code = normalize(discountCode);
        if (code.isEmpty()) {
            return 0;
        }
        Integer percent = DISCOUNTS.get(code);
        return percent == null ? -1 : percent;
    }

    private static String normalize(String code) {
        return code == null ? "" : code.trim().toUpperCase();
    }

    public String getDiscountCode() {
        return discountCode;
    }

    @Override
    public int calculatePrice() {
        int fullPrice = getSeats().size() * SEAT_PRICE;
        return fullPrice * (100 - Math.max(0, discountPercent(discountCode))) / 100;
    }
}
