import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Fields and behaviour that every ticket shares. Each subclass decides its own
 * price by overriding calculatePrice().
 */
public abstract class Ticket implements TicketInterface, Serializable {
    private static final long serialVersionUID = 1L;

    private final String customerName;
    private final String movie;
    private final String showtime;
    private final List<String> seats;

    protected Ticket(String customerName, String movie, String showtime, List<String> seats) {
        validateName(customerName);
        if (movie == null || movie.trim().isEmpty()) {
            throw new IllegalArgumentException("Please choose a movie.");
        }
        if (showtime == null || showtime.trim().isEmpty()) {
            throw new IllegalArgumentException("Please choose a showtime.");
        }
        if (seats == null || seats.isEmpty()) {
            throw new IllegalArgumentException("Please select at least one seat.");
        }
        this.customerName = customerName.trim();
        this.movie = movie;
        this.showtime = showtime;
        this.seats = new ArrayList<>(seats);
    }

    /** Lets the Data Entry page check the name before moving on to seat selection. */
    public static void validateName(String customerName) {
        if (customerName == null || customerName.trim().isEmpty()) {
            throw new IllegalArgumentException("Customer name cannot be blank.");
        }
        if (customerName.matches(".*\\d.*")) {
            throw new IllegalArgumentException("Customer name cannot contain numbers.");
        }
    }

    /**
     * Used by subclasses: every seat must be in this ticket type's section of the hall,
     * e.g. rows "ABCDE" with 6 seats per row.
     */
    protected static void checkSeatSection(List<String> seats, String rows, int seatsPerRow, String typeName) {
        for (String seat : seats) {
            boolean valid = seat != null && seat.length() >= 2 && rows.indexOf(seat.charAt(0)) >= 0;
            if (valid) {
                try {
                    int number = Integer.parseInt(seat.substring(1));
                    valid = number >= 1 && number <= seatsPerRow;
                } catch (NumberFormatException e) {
                    valid = false;
                }
            }
            if (!valid) {
                throw new IllegalArgumentException("Seat " + seat + " is not a " + typeName + " seat.\n"
                        + typeName + " tickets use rows " + rows.charAt(0) + "-" + rows.charAt(rows.length() - 1) + ".");
            }
        }
    }

    @Override
    public final String getCustomerName() {
        return customerName;
    }

    @Override
    public String getMovie() {
        return movie;
    }

    public String getShowtime() {
        return showtime;
    }

    public List<String> getSeats() {
        return Collections.unmodifiableList(seats);
    }

    @Override
    public String getSummary() {
        return "Customer: " + customerName + "\n"
                + "Movie: " + movie + "   |   Showtime: " + showtime + "\n"
                + "Seats: " + String.join(", ", seats) + "\n"
                + "Ticket: " + getClass().getSimpleName()
                + "   |   Total: " + String.format("%,d THB", calculatePrice());
    }

    @Override
    public abstract int calculatePrice();
}
