/**
 * Shared contract for every ticket type. BookingStore keeps its list as
 * ArrayList<TicketInterface>, so Standard and Premium tickets live in one list.
 */
public interface TicketInterface {
    String getCustomerName();

    String getMovie();

    int calculatePrice();

    String getSummary();
}
