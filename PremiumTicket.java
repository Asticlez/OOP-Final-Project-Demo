import java.util.List;

/** Premium seat at 400 THB, plus a snack package for each seat. */
public class PremiumTicket extends Ticket {
    private static final long serialVersionUID = 1L;

    public static final int SEAT_PRICE = 400;
    public static final String ROWS = "FGHI";    // back section of the same hall, wider seats
    public static final int SEATS_PER_ROW = 4;
    private static final String[] SNACK_PACKAGES = {"Popcorn Combo", "Nachos Combo", "Hot Dog Combo"};
    private static final int[] SNACK_PRICES = {120, 150, 140};

    private final String snackPackage;

    public PremiumTicket(String customerName, String movie, String showtime,
                         List<String> seats, String snackPackage) {
        super(customerName, movie, showtime, seats);
        checkSeatSection(getSeats(), ROWS, SEATS_PER_ROW, "Premium");
        if (snackPrice(snackPackage) < 0) {
            throw new IllegalArgumentException("Please choose a snack package.");
        }
        this.snackPackage = snackPackage;
    }

    public static String[] getSnackPackages() {
        return SNACK_PACKAGES.clone();
    }

    /** Price of one snack package, or -1 if the package does not exist. */
    public static int snackPrice(String snackPackage) {
        for (int i = 0; i < SNACK_PACKAGES.length; i++) {
            if (SNACK_PACKAGES[i].equals(snackPackage)) {
                return SNACK_PRICES[i];
            }
        }
        return -1;
    }

    public String getSnackPackage() {
        return snackPackage;
    }

    @Override
    public int calculatePrice() {
        return getSeats().size() * (SEAT_PRICE + snackPrice(snackPackage));
    }
}
