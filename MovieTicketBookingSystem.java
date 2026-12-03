import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicArrowButton;
import javax.swing.plaf.basic.BasicComboBoxUI;
import java.awt.*;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Swing front end. Pages: Landing -> Data Entry -> Seat selection -> Review,
 * and Landing -> Search. All pages share one BookingStore.
 */
public class MovieTicketBookingSystem extends JFrame {
    // 2026 catalogue for this classroom prototype; times are sample sessions.
    private static final String[] MOVIE_TITLES = {
        "Avengers: Doomsday", "Toy Story 5", "The Super Mario Galaxy Movie",
        "The Mandalorian and Grogu", "Moana (2026)", "Hoppers"
    };

    // Theme (same warm cinema palette as the proposal slides).
    private static final Color BACKGROUND = new Color(249, 245, 239);
    private static final Color CARD = Color.WHITE;
    private static final Color LINE = new Color(222, 205, 190);
    private static final Color DARK = new Color(35, 27, 28);
    private static final Color GOLD = new Color(226, 183, 122);
    private static final Color ACCENT = new Color(154, 59, 50);
    private static final Color ACCENT_DARK = new Color(124, 44, 37);
    private static final Color ACCENT_TINT = new Color(246, 231, 226);
    private static final Color TEXT = new Color(40, 32, 32);
    private static final Color MUTED = new Color(115, 100, 95);
    private static final Color BOOKED = new Color(222, 216, 210);
    private static final Color PREMIUM_SEAT = new Color(252, 241, 222); // gold-tinted premium seats
    private static final String FONT = Font.SANS_SERIF; // logical font, so Thai names display too
    private static final Font BASE_FONT = new Font(FONT, Font.PLAIN, 16);

    private final BookingStore store = new BookingStore();

    // The booking being created, kept while moving between Data Entry, Seats and Review.
    private String draftName = "";
    private String draftMovie;
    private String draftShowtime;
    private String draftDiscountCode = "";
    private String draftSnackPackage;
    private List<String> draftSeats = new ArrayList<>();
    // One booking can hold a StandardTicket, a PremiumTicket, or one of each.
    private List<TicketInterface> pendingTickets = new ArrayList<>();

    private JPanel seatPanel;
    private final JPanel pageHolder = new JPanel(new BorderLayout());

    public MovieTicketBookingSystem() {
        setTitle("Movie Ticket Booking System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        store.loadFromFile();
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                store.saveToFile();
            }
        });
        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(appBar(), BorderLayout.NORTH);
        getContentPane().add(pageHolder, BorderLayout.CENTER);
        showLandingPage();
        // 1120 x 840, or smaller if the screen is smaller.
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(1120, screen.width), Math.min(840, screen.height));
        setMinimumSize(new Dimension(1020, 720));
        setLocationRelativeTo(null);
        setVisible(true);
    }

    // ---------------------------------------------------------------- Landing page

    private void showLandingPage() {
        JPanel page = basePage("Welcome", "What would you like to do?", 0);

        JButton createButton = bigChoiceButton("Create Booking",
                "Choose a movie, showtime and seats for a customer.", true);
        createButton.addActionListener(e -> {
            clearDraft();
            showDataEntryPage();
        });
        JButton searchButton = bigChoiceButton("Search Bookings",
                "Find a booking by name, movie, discount code or snack.", false);
        searchButton.addActionListener(e -> showSearchPage());

        JPanel choices = new JPanel(new GridLayout(1, 2, 24, 0));
        choices.setOpaque(false);
        choices.add(createButton);
        choices.add(searchButton);
        choices.setPreferredSize(new Dimension(760, 190));

        JLabel count = new JLabel("Bookings in the list: " + store.getTickets().size(), SwingConstants.CENTER);
        count.setForeground(MUTED);

        JPanel column = new JPanel(new BorderLayout(0, 22));
        column.setOpaque(false);
        column.add(choices, BorderLayout.CENTER);
        column.add(count, BorderLayout.SOUTH);

        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        center.add(column);
        page.add(center, BorderLayout.CENTER);
        showPage(page);
    }

    // ---------------------------------------------------------------- Data Entry page

    private void showDataEntryPage() {
        JPanel page = basePage("Book a movie", "Enter the customer's name and choose a movie and showtime.", 1);

        JTextField nameField = textField(draftName);
        JComboBox<String> movieBox = comboBox(MOVIE_TITLES);
        JComboBox<String> timeBox = comboBox(new String[0]);

        // Restore the draft when coming back from the seat page.
        if (draftMovie != null) movieBox.setSelectedItem(draftMovie);
        fillShowtimes(timeBox, (String) movieBox.getSelectedItem());
        if (draftShowtime != null) timeBox.setSelectedItem(draftShowtime);

        JLabel priceHint = hintLabel("<html>Seat types are picked on the seat map:<br>"
                + "\u2022 Standard, rows A-E: " + StandardTicket.SEAT_PRICE + " THB per seat, discount code allowed<br>"
                + "\u2022 Premium, rows F-I: " + PremiumTicket.SEAT_PRICE + " THB per seat + a combo set</html>");

        movieBox.addActionListener(e -> fillShowtimes(timeBox, (String) movieBox.getSelectedItem()));

        JPanel form = new JPanel(new GridLayout(0, 1, 0, 14));
        form.setOpaque(false);
        form.add(formRow(fieldLabel("Customer name"), nameField));
        form.add(formRow(fieldLabel("Movie"), movieBox));
        form.add(formRow(fieldLabel("Showtime"), timeBox));

        JPanel formBody = new JPanel(new BorderLayout(0, 16));
        formBody.setOpaque(false);
        formBody.add(form, BorderLayout.NORTH);
        formBody.add(priceHint, BorderLayout.CENTER);

        // Full booking list, refreshed every time this page is shown.
        JTextArea listArea = readOnlyArea();
        listArea.setText(store.getTickets().isEmpty()
                ? "No bookings yet.\n\nConfirmed bookings will appear here."
                : formatTickets(store.getTickets()));
        listArea.setCaretPosition(0);

        JPanel center = new JPanel(new GridLayout(1, 2, 24, 0));
        center.setOpaque(false);
        center.add(card("Booking details", formBody));
        center.add(card("All bookings (" + store.getTickets().size() + ")", scroll(listArea)));
        page.add(center, BorderLayout.CENTER);

        JButton continueButton = primaryButton("Continue to Seat Selection  \u2192");
        continueButton.addActionListener(e -> {
            try {
                Ticket.validateName(nameField.getText());
                String movie = (String) movieBox.getSelectedItem();
                String showtime = (String) timeBox.getSelectedItem();
                if (!movie.equals(draftMovie) || !showtime.equals(draftShowtime)) {
                    draftSeats = new ArrayList<>(); // seats belong to one showtime
                }
                draftName = nameField.getText().trim();
                draftMovie = movie;
                draftShowtime = showtime;
                showSeatSelectionPage();
            } catch (IllegalArgumentException ex) {
                showError(ex.getMessage());
            }
        });
        page.add(buttonRow(backToHomeButton(), continueButton), BorderLayout.SOUTH);
        showPage(page);
        nameField.requestFocusInWindow();
    }

    private void fillShowtimes(JComboBox<String> timeBox, String movie) {
        String[] showtimes;
        switch (movie) {
            case "Avengers: Doomsday":
                showtimes = new String[]{"10:00", "12:00", "14:00", "16:00", "18:00", "20:00", "22:00"};
                break;
            case "Toy Story 5":
                showtimes = new String[]{"10:00", "11:45", "13:30", "15:15", "17:00", "18:45"};
                break;
            case "The Super Mario Galaxy Movie":
                showtimes = new String[]{"10:30", "12:15", "14:00", "15:45", "17:30", "19:15"};
                break;
            case "The Mandalorian and Grogu":
                showtimes = new String[]{"11:00", "13:15", "15:30", "17:45", "20:00", "22:15"};
                break;
            case "Moana (2026)":
                showtimes = new String[]{"10:15", "12:30", "14:45", "17:00", "19:15", "21:30"};
                break;
            default:
                showtimes = new String[]{"10:45", "12:45", "14:45", "16:45", "18:45", "20:45"};
        }
        timeBox.removeAllItems();
        for (String time : showtimes) timeBox.addItem(time);
    }

    // ---------------------------------------------------------------- Seat selection page

    private void showSeatSelectionPage() {
        JPanel page = basePage("Choose seats",
                draftMovie + "   \u00b7   " + draftShowtime + "   \u00b7   " + draftName, 2);

        // ---- Right side: what is selected, the extras for each seat type, and the total.
        JLabel emptyHint = hintLabel("<html>Click seats on the map.<br><br>Rows A-E are Standard seats.<br>"
                + "Rows F-I are Premium seats<br>(wider, with a combo set).<br><br>"
                + "You can mix both types in one booking.</html>");

        JLabel standardSeatsLabel = valueLabel();
        JTextField discountField = textField(draftDiscountCode);
        JLabel codeHint = hintLabel("");
        JPanel standardBlock = stack(
                fieldLabel("Standard seats  \u00b7  " + StandardTicket.SEAT_PRICE + " THB"), standardSeatsLabel,
                Box.createVerticalStrut(8), fieldLabel("Discount code (optional)"), discountField, codeHint);

        JLabel premiumSeatsLabel = valueLabel();
        JComboBox<String> snackBox = comboBox(PremiumTicket.getSnackPackages());
        if (draftSnackPackage != null) snackBox.setSelectedItem(draftSnackPackage);
        JLabel snackHint = hintLabel("");
        JPanel premiumBlock = stack(
                fieldLabel("Premium seats  \u00b7  " + PremiumTicket.SEAT_PRICE + " THB"), premiumSeatsLabel,
                Box.createVerticalStrut(8), fieldLabel("Combo set (one per seat)"), snackBox, snackHint);

        JLabel totalLabel = new JLabel();
        totalLabel.setFont(BASE_FONT.deriveFont(Font.BOLD, 26f));
        totalLabel.setForeground(ACCENT);
        JPanel totalBox = new JPanel(new BorderLayout(0, 2));
        totalBox.setBackground(ACCENT_TINT);
        totalBox.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        totalBox.add(fieldLabel("Total"), BorderLayout.NORTH);
        totalBox.add(totalLabel, BorderLayout.CENTER);

        JPanel sideContent = stack(emptyHint, standardBlock, Box.createVerticalStrut(18), premiumBlock);
        JPanel side = card("Selected seats", sideContent);
        side.add(totalBox, BorderLayout.SOUTH);
        side.setPreferredSize(new Dimension(320, 10));

        // Runs after every seat click, code change or combo change.
        Runnable refresh = () -> {
            List<String> standardSeats = seatsInRows(selectedSeats(), StandardTicket.ROWS);
            List<String> premiumSeats = seatsInRows(selectedSeats(), PremiumTicket.ROWS);
            emptyHint.setVisible(standardSeats.isEmpty() && premiumSeats.isEmpty());
            standardBlock.setVisible(!standardSeats.isEmpty());
            premiumBlock.setVisible(!premiumSeats.isEmpty());
            standardSeatsLabel.setText(String.join(", ", standardSeats));
            premiumSeatsLabel.setText(String.join(", ", premiumSeats));

            String code = discountField.getText();
            int percent = StandardTicket.discountPercent(code);
            if (percent < 0) {
                codeHint.setText("<html><font color='#9A3B32'><b>Code not found.</b></font><br>Valid: "
                        + StandardTicket.describeDiscountCodes() + "</html>");
                code = ""; // preview the price without a discount until the code is fixed
            } else if (percent > 0) {
                codeHint.setText(percent + "% off the Standard seats");
            } else {
                codeHint.setText("<html>" + StandardTicket.describeDiscountCodes() + "</html>");
            }
            String snack = (String) snackBox.getSelectedItem();
            snackHint.setText("+" + PremiumTicket.snackPrice(snack) + " THB per Premium seat");

            // Polymorphism: each ticket works out its own price.
            int total = 0;
            for (TicketInterface ticket : createTickets(standardSeats, premiumSeats, code, snack)) {
                total += ticket.calculatePrice();
            }
            totalLabel.setText(String.format("%,d THB", total));
            side.revalidate();
            side.repaint();
        };

        discountField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { refresh.run(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { refresh.run(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { refresh.run(); }
        });
        snackBox.addActionListener(e -> refresh.run());

        // ---- Left side: seat types with prices, the screen, then one hall with both sections.
        JPanel legend = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        legend.setOpaque(false);
        legend.add(legendItem(CARD, LINE, "<html><b>Standard</b>  " + StandardTicket.SEAT_PRICE + " THB</html>"));
        legend.add(legendItem(PREMIUM_SEAT, GOLD, "<html><b>Premium</b>  " + PremiumTicket.SEAT_PRICE
                + " THB + combo</html>"));
        legend.add(legendItem(ACCENT, ACCENT, "Selected"));
        legend.add(legendItem(BOOKED, BOOKED, "Booked"));

        seatPanel = new JPanel();
        seatPanel.setOpaque(false);
        seatPanel.setLayout(new BoxLayout(seatPanel, BoxLayout.Y_AXIS));
        addSeatRows(StandardTicket.ROWS, StandardTicket.SEATS_PER_ROW, 64, 32, false, refresh);
        seatPanel.add(Box.createVerticalStrut(14)); // walkway between the two sections
        addSeatRows(PremiumTicket.ROWS, PremiumTicket.SEATS_PER_ROW, 101, 36, true, refresh);

        JPanel seatHolder = new JPanel(new GridBagLayout());
        seatHolder.setOpaque(false);
        seatHolder.add(seatPanel);

        // Scrolls only on small screens instead of squashing the seats.
        JScrollPane seatScroll = new JScrollPane(seatHolder);
        seatScroll.setBorder(BorderFactory.createEmptyBorder());
        seatScroll.setOpaque(false);
        seatScroll.getViewport().setOpaque(false);
        seatScroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel hallTop = new JPanel(new BorderLayout(0, 12));
        hallTop.setOpaque(false);
        hallTop.add(legend, BorderLayout.NORTH);
        hallTop.add(new ScreenPanel(), BorderLayout.CENTER);

        JPanel hall = new JPanel(new BorderLayout(0, 6));
        hall.setOpaque(false);
        hall.add(hallTop, BorderLayout.NORTH);
        hall.add(seatScroll, BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout(20, 0));
        center.setOpaque(false);
        center.add(card(null, hall), BorderLayout.CENTER);
        center.add(side, BorderLayout.EAST);
        page.add(center, BorderLayout.CENTER);
        refresh.run();

        Runnable keepDraft = () -> {
            draftSeats = selectedSeats();
            draftDiscountCode = discountField.getText().trim().toUpperCase();
            draftSnackPackage = (String) snackBox.getSelectedItem();
        };
        JButton backButton = secondaryButton("\u2190  Back");
        backButton.addActionListener(e -> {
            keepDraft.run();
            showDataEntryPage();
        });
        // Always enabled: pressing it with no seats shows the "missing seats" error.
        JButton continueButton = primaryButton("Continue to Review  \u2192");
        continueButton.addActionListener(e -> {
            try {
                keepDraft.run();
                if (draftSeats.isEmpty()) {
                    throw new IllegalArgumentException("Please select at least one seat.");
                }
                pendingTickets = createTickets(seatsInRows(draftSeats, StandardTicket.ROWS),
                        seatsInRows(draftSeats, PremiumTicket.ROWS), draftDiscountCode, draftSnackPackage);
                showReviewPage();
            } catch (IllegalArgumentException ex) {
                showError(ex.getMessage());
            }
        });
        page.add(buttonRow(backToHomeButton(), backButton, continueButton), BorderLayout.SOUTH);
        showPage(page);
    }

    /** Adds one section of rows, with the row letter on both sides like a real hall. */
    private void addSeatRows(String rows, int seatsPerRow, int seatWidth, int seatHeight,
                             boolean premium, Runnable onChange) {
        for (char row : rows.toCharArray()) {
            JPanel rowPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
            rowPanel.setOpaque(false);
            rowPanel.add(rowLetter(row, seatHeight));
            for (int i = 1; i <= seatsPerRow; i++) {
                String seat = row + String.valueOf(i);
                SeatButton seatButton = new SeatButton(seat, seatWidth, seatHeight, premium);
                if (store.isSeatBooked(draftMovie, draftShowtime, seat)) {
                    seatButton.setEnabled(false);
                    seatButton.setToolTipText("Already booked");
                } else {
                    seatButton.setToolTipText((premium ? "Premium" : "Standard") + " seat " + seat);
                    seatButton.setSelected(draftSeats.contains(seat));
                    seatButton.addActionListener(e -> {
                        seatButton.setSelected(!seatButton.isSelected());
                        onChange.run();
                    });
                }
                if (i == seatsPerRow / 2 + 1) rowPanel.add(Box.createHorizontalStrut(36)); // aisle
                rowPanel.add(seatButton);
            }
            rowPanel.add(rowLetter(row, seatHeight));
            rowPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, rowPanel.getPreferredSize().height));
            seatPanel.add(rowPanel);
            seatPanel.add(Box.createVerticalStrut(5));
        }
    }

    private JLabel rowLetter(char row, int height) {
        JLabel label = new JLabel(String.valueOf(row), SwingConstants.CENTER);
        label.setFont(BASE_FONT.deriveFont(Font.BOLD, 15f));
        label.setForeground(MUTED);
        label.setPreferredSize(new Dimension(24, height));
        return label;
    }

    private ArrayList<String> selectedSeats() {
        ArrayList<String> seats = new ArrayList<>();
        if (seatPanel != null) {
            for (Component row : seatPanel.getComponents()) {
                if (!(row instanceof JPanel)) continue; // spacers
                for (Component component : ((JPanel) row).getComponents()) {
                    if (component instanceof SeatButton && ((SeatButton) component).isSelected()) {
                        seats.add(((SeatButton) component).getText());
                    }
                }
            }
        }
        return seats;
    }

    /** Keeps only the seats whose row letter is in the given section, e.g. "ABCDE". */
    private static List<String> seatsInRows(List<String> seats, String rows) {
        List<String> result = new ArrayList<>();
        for (String seat : seats) {
            if (rows.indexOf(seat.charAt(0)) >= 0) result.add(seat);
        }
        return result;
    }

    /**
     * Creates one ticket per seat type that was picked: a StandardTicket for rows A-E
     * and a PremiumTicket for rows F-I. The constructors throw IllegalArgumentException
     * for bad input (e.g. an unknown discount code).
     */
    private List<TicketInterface> createTickets(List<String> standardSeats, List<String> premiumSeats,
                                                String discountCode, String snackPackage) {
        List<TicketInterface> tickets = new ArrayList<>();
        if (!standardSeats.isEmpty()) {
            tickets.add(new StandardTicket(draftName, draftMovie, draftShowtime, standardSeats, discountCode));
        }
        if (!premiumSeats.isEmpty()) {
            tickets.add(new PremiumTicket(draftName, draftMovie, draftShowtime, premiumSeats, snackPackage));
        }
        return tickets;
    }

    // ---------------------------------------------------------------- Review page

    private void showReviewPage() {
        JPanel page = basePage("Review booking", "Check the details with the customer before confirming.", 3);

        JPanel details = new JPanel(new GridBagLayout());
        details.setOpaque(false);
        int row = 0;
        row = detailRow(details, row, "Guest", draftName);
        row = detailRow(details, row, "Movie", draftMovie);
        row = detailRow(details, row, "Showtime", draftShowtime);

        StringBuilder priceRule = new StringBuilder("<html>");
        int total = 0;
        for (TicketInterface pending : pendingTickets) {
            Ticket ticket = (Ticket) pending;
            String seats = String.join(", ", ticket.getSeats());
            int count = ticket.getSeats().size();
            if (ticket instanceof StandardTicket) {
                String code = ((StandardTicket) ticket).getDiscountCode();
                int percent = StandardTicket.discountPercent(code);
                row = detailRow(details, row, "Standard seats", seats + "   \u00b7   "
                        + (code.isEmpty() ? "no discount code" : code + " (" + percent + "% off)"));
                priceRule.append("Standard: ").append(count).append(" \u00d7 ").append(StandardTicket.SEAT_PRICE)
                        .append(" THB").append(code.isEmpty() ? "" : ", " + percent + "% off");
            } else if (ticket instanceof PremiumTicket) {
                String snack = ((PremiumTicket) ticket).getSnackPackage();
                row = detailRow(details, row, "Premium seats", seats + "   \u00b7   " + snack);
                priceRule.append("Premium: ").append(count).append(" \u00d7 (").append(PremiumTicket.SEAT_PRICE)
                        .append(" + ").append(PremiumTicket.snackPrice(snack)).append(" combo) THB");
            }
            // Polymorphism: the same call gives a different price for each subclass.
            priceRule.append(" = ").append(String.format("%,d THB", pending.calculatePrice())).append("<br>");
            total += pending.calculatePrice();
        }
        priceRule.append("</html>");

        JComboBox<String> paymentBox = comboBox(new String[]{"Credit/Debit Card", "Cash", "Mobile Banking"});
        paymentBox.setPreferredSize(new Dimension(280, 42));
        row = detailRow(details, row, "Payment method", paymentBox);

        JLabel totalLabel = new JLabel(String.format("%,d THB", total));
        totalLabel.setFont(BASE_FONT.deriveFont(Font.BOLD, 30f));
        totalLabel.setForeground(ACCENT);
        JPanel totalBox = new JPanel(new BorderLayout(0, 4));
        totalBox.setBackground(ACCENT_TINT);
        totalBox.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        totalBox.add(fieldLabel("Total"), BorderLayout.NORTH);
        totalBox.add(totalLabel, BorderLayout.CENTER);
        totalBox.add(hintLabel(priceRule.toString()), BorderLayout.SOUTH);

        JPanel body = new JPanel(new BorderLayout(0, 20));
        body.setOpaque(false);
        body.add(details, BorderLayout.NORTH);
        body.add(totalBox, BorderLayout.SOUTH);
        page.add(card(null, body), BorderLayout.CENTER);

        int paidTotal = total;
        JButton backButton = secondaryButton("\u2190  Back");
        backButton.addActionListener(e -> showSeatSelectionPage());
        JButton confirmButton = primaryButton("Confirm Booking  \u2713");
        confirmButton.addActionListener(e -> {
            try {
                for (TicketInterface ticket : pendingTickets) {
                    store.addTicket(ticket);
                }
                store.saveToFile();
                JOptionPane.showMessageDialog(this,
                        "Booking saved for " + draftName + ".\nPaid by "
                                + paymentBox.getSelectedItem() + ": " + String.format("%,d THB", paidTotal),
                        "Booking confirmed", JOptionPane.INFORMATION_MESSAGE);
                clearDraft();
                showDataEntryPage(); // shows the refreshed full list
            } catch (IllegalArgumentException ex) {
                showError(ex.getMessage());
            }
        });
        page.add(buttonRow(backToHomeButton(), backButton, confirmButton), BorderLayout.SOUTH);
        showPage(page);
    }

    private int detailRow(JPanel panel, int row, String label, String value) {
        JLabel valueLabel = new JLabel(value);
        valueLabel.setFont(BASE_FONT.deriveFont(Font.BOLD, 17f));
        return detailRow(panel, row, label, valueLabel);
    }

    private int detailRow(JPanel panel, int row, String label, JComponent value) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.insets = new Insets(7, 0, 7, 24);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;
        JLabel name = new JLabel(label);
        name.setForeground(MUTED);
        name.setPreferredSize(new Dimension(180, 28));
        panel.add(name, c);
        c.gridx = 1;
        c.weightx = 1;
        c.insets = new Insets(7, 0, 7, 0);
        panel.add(value, c);
        return row + 1;
    }

    // ---------------------------------------------------------------- Search page

    private void showSearchPage() {
        JPanel page = basePage("Search bookings",
                "All bookings are listed below. Type in the box to narrow them down.", 0);

        JComboBox<String> criterionBox = comboBox(BookingStore.SEARCH_CRITERIA);
        criterionBox.setPreferredSize(new Dimension(300, 42));
        PlaceholderField valueField = new PlaceholderField();
        valueField.setBorder(inputBorder());
        valueField.setPreferredSize(new Dimension(320, 42));
        JButton searchButton = primaryButton("Search");
        JButton clearButton = secondaryButton("Clear");

        JTextArea resultsArea = readOnlyArea();
        JLabel resultsTitle = sectionLabel("");

        // An empty box shows every booking; otherwise BookingStore.search() filters the list.
        Runnable runSearch = () -> {
            String criterion = (String) criterionBox.getSelectedItem();
            String value = valueField.getText().trim();
            List<TicketInterface> matches;
            if (value.isEmpty()) {
                matches = store.getTickets();
                resultsTitle.setText("Showing all bookings (" + matches.size() + ")");
            } else {
                matches = store.search(criterion, value);
                resultsTitle.setText(matches.size() + (matches.size() == 1 ? " booking" : " bookings") + " where "
                        + criterion.replaceAll(" \\(.*\\)", "").toLowerCase() + " contains \"" + value + "\"");
            }
            if (matches.isEmpty()) {
                resultsArea.setText(value.isEmpty()
                        ? "No bookings yet. Create one from the Home page."
                        : "No bookings found.\n\nCheck the spelling, or choose a different option in \"Search by\".");
            } else {
                resultsArea.setText(formatTickets(matches));
            }
            resultsArea.setCaretPosition(0);
        };

        Runnable updatePlaceholder = () -> {
            String criterion = (String) criterionBox.getSelectedItem();
            if (BookingStore.DISCOUNT_CODE.equals(criterion)) {
                valueField.setPlaceholder("Type a discount code, e.g. STUDENT");
            } else if (BookingStore.SNACK_PACKAGE.equals(criterion)) {
                valueField.setPlaceholder("Type a snack, e.g. Popcorn");
            } else if (BookingStore.MOVIE_TITLE.equals(criterion)) {
                valueField.setPlaceholder("Type part of a movie title, e.g. Avengers");
            } else {
                valueField.setPlaceholder("Type the customer's name, e.g. Paramet");
            }
        };
        updatePlaceholder.run();
        runSearch.run();

        criterionBox.addActionListener(e -> {
            updatePlaceholder.run();
            runSearch.run();
            valueField.requestFocusInWindow();
        });
        // Results update while typing; the Search button and Enter key do the same.
        valueField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { runSearch.run(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { runSearch.run(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { runSearch.run(); }
        });
        searchButton.addActionListener(e -> runSearch.run());
        valueField.addActionListener(e -> runSearch.run());
        clearButton.addActionListener(e -> {
            valueField.setText("");
            valueField.requestFocusInWindow();
        });

        JPanel inputs = new JPanel(new GridBagLayout());
        inputs.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(0, 0, 6, 12);
        c.anchor = GridBagConstraints.WEST;
        c.gridy = 0;
        c.gridx = 0;
        inputs.add(fieldLabel("1.  Search by"), c);
        c.gridx = 1;
        inputs.add(fieldLabel("2.  Type what to find"), c);
        c.gridy = 1;
        c.gridx = 0;
        c.fill = GridBagConstraints.BOTH;
        inputs.add(criterionBox, c);
        c.gridx = 1;
        c.weightx = 1;
        inputs.add(valueField, c);
        c.gridx = 2;
        c.weightx = 0;
        inputs.add(searchButton, c);
        c.gridx = 3;
        c.insets = new Insets(0, 0, 6, 0);
        inputs.add(clearButton, c);

        JPanel results = new JPanel(new BorderLayout(0, 12));
        results.setOpaque(false);
        results.add(resultsTitle, BorderLayout.NORTH);
        results.add(scroll(resultsArea), BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout(0, 18));
        center.setOpaque(false);
        center.add(card(null, inputs), BorderLayout.NORTH);
        center.add(card(null, results), BorderLayout.CENTER);
        page.add(center, BorderLayout.CENTER);

        page.add(buttonRow(backToHomeButton()), BorderLayout.SOUTH);
        showPage(page);
        valueField.requestFocusInWindow();
    }

    // ---------------------------------------------------------------- Shared helpers

    private String formatTickets(List<TicketInterface> tickets) {
        StringBuilder text = new StringBuilder();
        int number = 1;
        for (TicketInterface ticket : tickets) {
            if (number > 1) text.append("\n- - - - - - - - - - - - - - - - - -\n\n");
            text.append("Booking #").append(number++).append("\n").append(ticket.getSummary()).append("\n");
            if (ticket instanceof StandardTicket) {
                String code = ((StandardTicket) ticket).getDiscountCode();
                text.append("Discount code: ").append(code.isEmpty() ? "none" : code).append("\n");
            } else if (ticket instanceof PremiumTicket) {
                text.append("Snack package: ").append(((PremiumTicket) ticket).getSnackPackage()).append("\n");
            }
        }
        return text.toString();
    }

    private void clearDraft() {
        draftName = "";
        draftMovie = null;
        draftShowtime = null;
        draftDiscountCode = "";
        draftSnackPackage = null;
        draftSeats = new ArrayList<>();
        pendingTickets = new ArrayList<>();
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Please check the input", JOptionPane.ERROR_MESSAGE);
    }

    private void showPage(JPanel page) {
        pageHolder.removeAll();
        pageHolder.add(page);
        pageHolder.revalidate();
        pageHolder.repaint();
    }

    private JPanel appBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(DARK);
        bar.setBorder(BorderFactory.createEmptyBorder(14, 32, 14, 32));
        JLabel brand = new JLabel("SFX Cinema  \u00b7  Central Phuket");
        brand.setFont(BASE_FONT.deriveFont(Font.BOLD, 18f));
        brand.setForeground(GOLD);
        JLabel app = new JLabel("Movie Ticket Booking System  \u00b7  Staff");
        app.setForeground(new Color(230, 222, 214));
        bar.add(brand, BorderLayout.WEST);
        bar.add(app, BorderLayout.EAST);
        return bar;
    }

    /** Page with a heading; step 1-3 shows the booking progress, 0 hides it. */
    private JPanel basePage(String title, String subtitle, int step) {
        JPanel page = new JPanel(new BorderLayout(0, 20));
        page.setBackground(BACKGROUND);
        page.setBorder(BorderFactory.createEmptyBorder(24, 32, 24, 32));

        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(BASE_FONT.deriveFont(Font.BOLD, 30f));
        titleLabel.setForeground(TEXT);
        JLabel subtitleLabel = new JLabel(subtitle);
        subtitleLabel.setForeground(MUTED);
        heading.add(titleLabel);
        heading.add(Box.createVerticalStrut(6));
        heading.add(subtitleLabel);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(heading, BorderLayout.WEST);
        if (step > 0) header.add(stepIndicator(step), BorderLayout.EAST);
        page.add(header, BorderLayout.NORTH);
        return page;
    }

    private JPanel stepIndicator(int current) {
        String[] steps = {"Details", "Seats", "Review"};
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 8));
        panel.setOpaque(false);
        for (int i = 0; i < steps.length; i++) {
            int number = i + 1;
            JLabel label = new JLabel(number + "  " + steps[i]);
            label.setOpaque(true);
            label.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(number == current ? ACCENT : LINE),
                    BorderFactory.createEmptyBorder(6, 14, 6, 14)));
            if (number == current) {
                label.setBackground(ACCENT);
                label.setForeground(Color.WHITE);
                label.setFont(BASE_FONT.deriveFont(Font.BOLD));
            } else {
                label.setBackground(CARD);
                label.setForeground(number < current ? TEXT : MUTED);
            }
            panel.add(label);
            if (number < steps.length) {
                JLabel arrow = new JLabel("\u203a");
                arrow.setForeground(MUTED);
                panel.add(arrow);
            }
        }
        return panel;
    }

    /** White panel with a thin border, optionally with a section title. */
    private JPanel card(String title, JComponent content) {
        JPanel card = new JPanel(new BorderLayout(0, 14));
        card.setBackground(CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE),
                BorderFactory.createEmptyBorder(20, 22, 20, 22)));
        if (title != null) card.add(sectionLabel(title), BorderLayout.NORTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JPanel formRow(JLabel label, JComponent field) {
        JPanel row = new JPanel(new BorderLayout(0, 6));
        row.setOpaque(false);
        row.add(label, BorderLayout.NORTH);
        row.add(field, BorderLayout.CENTER);
        return row;
    }

    private JLabel sectionLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(BASE_FONT.deriveFont(Font.BOLD, 19f));
        label.setForeground(TEXT);
        return label;
    }

    private JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(BASE_FONT.deriveFont(Font.BOLD, 15f));
        label.setForeground(TEXT);
        return label;
    }

    private JLabel hintLabel(String text) {
        return hintLabel(text, SwingConstants.LEADING);
    }

    private JLabel hintLabel(String text, int alignment) {
        JLabel label = new JLabel(text, alignment);
        label.setFont(BASE_FONT.deriveFont(15f));
        label.setForeground(MUTED);
        label.setVerticalAlignment(SwingConstants.TOP);
        return label;
    }

    /** Bold value text used in the "Selected seats" panel. */
    private JLabel valueLabel() {
        JLabel label = new JLabel();
        label.setFont(BASE_FONT.deriveFont(Font.BOLD, 17f));
        label.setForeground(ACCENT);
        return label;
    }

    /** Puts components under each other, left-aligned; fields keep their normal height. */
    private JPanel stack(Component... components) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        for (Component component : components) {
            if (component instanceof JComponent) {
                JComponent c = (JComponent) component;
                c.setAlignmentX(Component.LEFT_ALIGNMENT);
                if (c instanceof JTextField || c instanceof JComboBox) {
                    c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
                }
                if (c instanceof JLabel || c instanceof JTextField || c instanceof JComboBox) {
                    c.setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createEmptyBorder(3, 0, 3, 0), c.getBorder()));
                }
            }
            panel.add(component);
        }
        return panel;
    }

    private JPanel legendItem(Color color, Color border, String text) {
        JPanel item = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        item.setOpaque(false);
        JLabel swatch = new JLabel();
        swatch.setOpaque(true);
        swatch.setBackground(color);
        swatch.setBorder(BorderFactory.createLineBorder(border, 2));
        swatch.setPreferredSize(new Dimension(18, 18));
        JLabel label = new JLabel(text);
        label.setForeground(MUTED);
        item.add(swatch);
        item.add(label);
        return item;
    }

    private static Border inputBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE),
                BorderFactory.createEmptyBorder(6, 10, 6, 10));
    }

    private JTextField textField(String text) {
        JTextField field = new JTextField(text);
        field.setBorder(inputBorder());
        field.setPreferredSize(new Dimension(200, 42));
        return field;
    }

    private JComboBox<String> comboBox(String[] items) {
        JComboBox<String> box = new JComboBox<>(items);
        box.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton arrow = new BasicArrowButton(SwingConstants.SOUTH, CARD, CARD, MUTED, CARD);
                arrow.setBorder(BorderFactory.createEmptyBorder());
                return arrow;
            }
        });
        box.setBackground(CARD);
        box.setForeground(TEXT);
        box.setBorder(BorderFactory.createLineBorder(LINE));
        box.setPreferredSize(new Dimension(200, 42));
        box.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        box.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                label.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
                if (index == -1) { // the value shown inside the closed box
                    label.setBackground(CARD);
                    label.setForeground(TEXT);
                }
                return label;
            }
        });
        return box;
    }

    private JTextArea readOnlyArea() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(BASE_FONT.deriveFont(15.5f));
        area.setForeground(TEXT);
        area.setBackground(new Color(253, 251, 248));
        area.setMargin(new Insets(12, 14, 12, 14));
        return area;
    }

    private JScrollPane scroll(JComponent content) {
        JScrollPane pane = new JScrollPane(content);
        pane.setBorder(BorderFactory.createLineBorder(LINE));
        pane.getVerticalScrollBar().setUnitIncrement(16);
        return pane;
    }

    private JButton primaryButton(String text) {
        return new FlatButton(text, ACCENT, ACCENT_DARK, Color.WHITE, null);
    }

    private JButton secondaryButton(String text) {
        return new FlatButton(text, CARD, ACCENT_TINT, TEXT, LINE);
    }

    private JButton bigChoiceButton(String title, String description, boolean primary) {
        String color = primary ? "#ffffff" : "#735f5a";
        JButton button = primary
                ? new FlatButton("", ACCENT, ACCENT_DARK, Color.WHITE, null)
                : new FlatButton("", CARD, ACCENT_TINT, TEXT, LINE);
        button.setText("<html><div style='text-align:center'><span style='font-size:20pt'><b>" + title
                + "</b></span><br><br><span style='color:" + color + "'>" + description
                + "</span></div></html>");
        button.setFont(BASE_FONT);
        return button;
    }

    private JButton backToHomeButton() {
        JButton button = secondaryButton("Back to Home");
        button.addActionListener(e -> showLandingPage());
        return button;
    }

    private JPanel buttonRow(JButton... buttons) {
        JPanel row = new JPanel(new GridLayout(1, buttons.length, 14, 0));
        row.setOpaque(false);
        for (JButton button : buttons) row.add(button);
        return row;
    }

    /** Flat rounded button with a hover colour. */
    private static class FlatButton extends JButton {
        private final Color fill;
        private final Color hoverFill;
        private final Color outline;

        FlatButton(String text, Color fill, Color hoverFill, Color textColor, Color outline) {
            super(text);
            this.fill = fill;
            this.hoverFill = hoverFill;
            this.outline = outline;
            setForeground(textColor);
            setFont(BASE_FONT.deriveFont(Font.BOLD, 16f));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(BorderFactory.createEmptyBorder(14, 22, 14, 22));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(getModel().isRollover() || getModel().isPressed() ? hoverFill : fill);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            if (outline != null) {
                g.setColor(outline);
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            }
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    /** Text field that shows grey example text while it is empty. */
    private static class PlaceholderField extends JTextField {
        private String placeholder = "";

        void setPlaceholder(String placeholder) {
            this.placeholder = placeholder;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (getText().isEmpty()) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g.setColor(new Color(170, 155, 150));
                g.setFont(getFont());
                Insets insets = getInsets();
                FontMetrics metrics = g.getFontMetrics();
                int y = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
                g.drawString(placeholder, insets.left + 2, y);
                g.dispose();
            }
        }
    }

    /** Seat that paints white or gold (Standard or Premium), red (selected) or grey (booked). */
    private static class SeatButton extends JButton {
        private final boolean premium;

        SeatButton(String seat, int width, int height, boolean premium) {
            super(seat);
            this.premium = premium;
            setFont(BASE_FONT.deriveFont(Font.BOLD, 15f));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setMargin(new Insets(0, 0, 0, 0));
            setPreferredSize(new Dimension(width, height));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        public void setSelected(boolean selected) {
            super.setSelected(selected);
            setForeground(selected ? Color.WHITE : TEXT);
        }

        @Override
        public void setEnabled(boolean enabled) {
            super.setEnabled(enabled);
            setCursor(Cursor.getPredefinedCursor(enabled ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill;
            Color border;
            if (!isEnabled()) {
                fill = BOOKED;
                border = BOOKED;
            } else if (isSelected()) {
                fill = ACCENT;
                border = ACCENT;
            } else {
                fill = premium ? PREMIUM_SEAT : CARD;
                border = getModel().isRollover() ? ACCENT : (premium ? GOLD : LINE);
            }
            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g.setColor(border);
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    /** Curved screen drawn above the seat rows. */
    private static class ScreenPanel extends JPanel {
        ScreenPanel() {
            setOpaque(false);
            setPreferredSize(new Dimension(600, 34));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(GOLD);
            g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int width = getWidth();
            g.draw(new java.awt.geom.QuadCurve2D.Double(60, 14, width / 2.0, -6, width - 60, 14));
            String text = "SCREEN";
            g.setColor(MUTED);
            g.setFont(BASE_FONT.deriveFont(Font.BOLD, 13f));
            g.drawString(text, (width - g.getFontMetrics().stringWidth(text)) / 2, 31);
            g.dispose();
        }
    }

    /** Applies the shared fonts and colours to every Swing component. */
    static void applyTheme() {
        for (Object key : UIManager.getDefaults().keySet().toArray()) {
            if (UIManager.get(key) instanceof Font) UIManager.put(key, BASE_FONT);
        }
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("OptionPane.background", BACKGROUND);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("TextField.caretForeground", ACCENT);
        UIManager.put("TextField.selectionBackground", ACCENT_TINT);
        UIManager.put("TextArea.selectionBackground", ACCENT_TINT);
        UIManager.put("ComboBox.background", CARD);
        UIManager.put("ComboBox.selectionBackground", ACCENT_TINT);
        UIManager.put("ComboBox.selectionForeground", TEXT);
        UIManager.put("List.selectionBackground", ACCENT_TINT);
        UIManager.put("List.selectionForeground", TEXT);
        UIManager.put("Button.disabledText", MUTED);
        UIManager.put("Button.margin", new Insets(10, 18, 10, 18));
    }

    public static void main(String[] args) {
        applyTheme();
        SwingUtilities.invokeLater(MovieTicketBookingSystem::new);
    }
}
