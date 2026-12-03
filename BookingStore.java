import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The one booking list shared by the Data Entry and Search pages.
 * Data Entry adds tickets; Search reads the same list.
 */
public class BookingStore {
    public static final String CUSTOMER_NAME = "Customer name";
    public static final String MOVIE_TITLE = "Movie title";
    public static final String DISCOUNT_CODE = "Discount code (Standard tickets)";
    public static final String SNACK_PACKAGE = "Snack package (Premium tickets)";
    public static final String[] SEARCH_CRITERIA = {CUSTOMER_NAME, MOVIE_TITLE, DISCOUNT_CODE, SNACK_PACKAGE};

    private static final String DATA_FILE = "tickets.dat";

    private final ArrayList<TicketInterface> tickets = new ArrayList<>();

    public void addTicket(TicketInterface ticket) {
        if (ticket == null) {
            throw new IllegalArgumentException("There is no ticket to add.");
        }
        tickets.add(ticket);
    }

    public List<TicketInterface> getTickets() {
        return Collections.unmodifiableList(tickets);
    }

    public boolean isSeatBooked(String movie, String showtime, String seat) {
        for (TicketInterface ticket : tickets) {
            if (ticket instanceof Ticket) {
                Ticket booked = (Ticket) ticket;
                if (booked.getMovie().equals(movie)
                        && booked.getShowtime().equals(showtime)
                        && booked.getSeats().contains(seat)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Returns every ticket whose chosen field contains the value (case ignored). */
    public List<TicketInterface> search(String criterion, String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("Please enter a value to search for.");
        }
        String wanted = value.trim().toLowerCase();
        List<TicketInterface> matches = new ArrayList<>();
        for (TicketInterface ticket : tickets) {
            String field = fieldToSearch(ticket, criterion);
            if (field != null && field.toLowerCase().contains(wanted)) {
                matches.add(ticket);
            }
        }
        return matches;
    }

    // Type-specific fields are read only after checking the ticket's type.
    private String fieldToSearch(TicketInterface ticket, String criterion) {
        switch (criterion) {
            case CUSTOMER_NAME:
                return ticket.getCustomerName();
            case MOVIE_TITLE:
                return ticket.getMovie();
            case DISCOUNT_CODE:
                if (ticket instanceof StandardTicket) {
                    return ((StandardTicket) ticket).getDiscountCode();
                }
                return null;
            case SNACK_PACKAGE:
                if (ticket instanceof PremiumTicket) {
                    return ((PremiumTicket) ticket).getSnackPackage();
                }
                return null;
            default:
                throw new IllegalArgumentException("Unknown search criterion: " + criterion);
        }
    }

    public void saveToFile() {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(DATA_FILE))) {
            out.writeObject(tickets);
        } catch (IOException e) {
            System.out.println("Could not save bookings: " + e.getMessage());
        }
    }

    public void loadFromFile() {
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(DATA_FILE))) {
            Object saved = in.readObject();
            if (saved instanceof List) {
                for (Object item : (List<?>) saved) {
                    if (item instanceof TicketInterface) {
                        tickets.add((TicketInterface) item);
                    }
                }
            }
        } catch (IOException | ClassNotFoundException e) {
            System.out.println("No saved bookings found. Starting with an empty list.");
        }
    }
}
