package ee.ut.math.tvt.salessystem.ui;

import ee.ut.math.tvt.salessystem.SalesSystemException;
import ee.ut.math.tvt.salessystem.access.AppView;
import ee.ut.math.tvt.salessystem.access.Role;
import ee.ut.math.tvt.salessystem.access.UserSession;
import ee.ut.math.tvt.salessystem.dao.HibernateSalesSystemDAO;
import ee.ut.math.tvt.salessystem.dao.SalesSystemDAO;
import ee.ut.math.tvt.salessystem.dataobjects.Purchase;
import ee.ut.math.tvt.salessystem.dataobjects.SoldItem;
import ee.ut.math.tvt.salessystem.dataobjects.StockItem;
import ee.ut.math.tvt.salessystem.logic.*;
import ee.ut.math.tvt.salessystem.util.MoneyCalculator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * A simple CLI (limited functionality).
 */
public class ConsoleUI {
    private static final Logger log = LogManager.getLogger(ConsoleUI.class);

    private final SalesSystemDAO dao;
    private final ShoppingCart cart;
    private final Warehouse warehouse;
    private final PurchaseHistory purchaseHistory;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private final UserSession userSession = new UserSession();
    private final ReceiptGenerator receiptGenerator = new ReceiptGenerator();

    public ConsoleUI(SalesSystemDAO dao) {
        this.dao = dao;
        cart = new ShoppingCart(dao);
        warehouse = new Warehouse(dao);
        purchaseHistory = new PurchaseHistory(dao);
    }

    public static void main(String[] args) throws Exception {
        HibernateSalesSystemDAO dao = new HibernateSalesSystemDAO();
        new StockDataInitializer(dao).initialize();
        ConsoleUI console = new ConsoleUI(dao);
        console.run();
        dao.close();
    }

    /**
     * Run the sales system CLI.
     */
    public void run() throws IOException {
        log.info("SalesSystem CLI started");
        System.out.println("===========================");
        System.out.println("=       Sales System      =");
        System.out.println("===========================");
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        Role role = askForRole(in);
        userSession.startSession(role);
        System.out.println("Working as: " + role);
        printUsage();
        while (true) {
            System.out.print("> ");
            String command = in.readLine();

            if(command == null || command.trim().equalsIgnoreCase("q")) {
                break;
            }

            processCommand(command.trim());
            System.out.println("Done. ");
        }
    }

    /**
     * Asks the user to select a role by number until a valid choice is entered.
     */
    private Role askForRole(BufferedReader in) throws IOException {
        Role[] roles = Role.values();
        while (true) {
            System.out.println("Select your role:");
            for (int i = 0; i < roles.length; i++) {
                System.out.println((i + 1) + ") " + roles[i]);
            }
            System.out.print("> ");
            String input = in.readLine();
            if (input == null) {
                log.info("Input closed before a role was selected, shutting down");
                System.exit(0);
            }
            try {
                return Role.fromMenuNumber(Integer.parseInt(input.trim()));
            } catch (IllegalArgumentException e) {
                log.debug("Invalid role selection: {}", input);
                System.out.println("Invalid choice. Enter a number from 1 to " + roles.length + ".");
            }
        }
    }

    private void showStock() {
        List<StockItem> stockItems = warehouse.getStockItems();
        System.out.println("-------------------------");
        for (StockItem item : stockItems) {
            System.out.println(item.getId() + " " + item.getName() + " " + MoneyCalculator.format(item.getPrice()) + " Euro (" + item.getQuantity() + " items) [" + item.getStatus() + "]");
        }
        if (stockItems.size() == 0) {
            System.out.println("\tNothing");
        }
        System.out.println("-------------------------");
    }

    private void changeStatus(String[] commandParts) {
        if (commandParts.length != 2) {
            System.out.println("Usage: s IDX");
            return;
        }

        long idx;
        try {
            idx = Long.parseLong(commandParts[1]);
        } catch (NumberFormatException e) {
            System.out.println("Product id must be a number");
            return;
        }

        try {
            warehouse.toggleStatus(idx);
            StockItem item = warehouse.getStockItemById(idx);
            System.out.println(item.getName() + " is now " + item.getStatus());
        } catch (SalesSystemException e) {
            System.out.println(e.getMessage());
        }
    }

    private void showCart() {
        System.out.println("-------------------------");
        for (SoldItem item : cart.getItems()) {
            System.out.println(item.getName() + " " + MoneyCalculator.format(item.getPrice()) + " Euro (" + item.getQuantity() + " items)");
        }
        if (cart.getItems().size() == 0) {
            System.out.println("\tNothing");
        }
        System.out.println("Total: " + MoneyCalculator.format(cart.getTotal()) + " Euro");

        System.out.println("-------------------------");
    }

    private void searchCart(String name) {
        if (name.isBlank()) {
            System.out.println("Usage: cs NAME");
            return;
        }

        List<SoldItem> matchingItems = cart.searchItems(name);

        System.out.println("-------------------------");

        for (SoldItem item : matchingItems) {
            System.out.println(item.getName() + " " + MoneyCalculator.format(item.getPrice())
                    + " Euro (" + item.getQuantity() + " items)");
        }

        if (matchingItems.isEmpty()) {
            System.out.println("No matching items");
        }

        System.out.println("-------------------------");
    }

    private String getSearchName(String command) {
        int spaceIndex= command.indexOf(' ');

        if (spaceIndex == -1) {
            return "";
        }
        return command.substring(spaceIndex + 1).trim();
    }

    private void findStock(String name) {
        if (name.isBlank()) {
            System.out.println("Usage: fs NAME");
            return;
        }

        List<StockItem> matchingItems = warehouse.findStockItemsByName(name);
        System.out.println("-------------------------");

        for (StockItem item : matchingItems) {
            System.out.println(item.getId() + " " + item.getName() + " "
                    + MoneyCalculator.format(item.getPrice())
                    + " Euro (" + item.getQuantity() + " items)");
        }

        if (matchingItems.isEmpty()) {
            System.out.println("No matching stock items");
        }

        System.out.println("-------------------------");
    }

    private void printUsage() {
        System.out.println("-------------------------");
        System.out.println("Usage:");

        //Commands available to all roles
        System.out.println("h\t\tShow this help");
        System.out.println("q\t\tQuit the application");

        //show warehouse commands only for allowed roles
        if (userSession.canAccess(AppView.WAREHOUSE)) {
            System.out.println("w\t\tShow warehouse contents");
            System.out.println("s IDX\t\tChange status (Active/Discontinued) of stock item with index IDX");
            System.out.println("n ID PRICE QTY NAME\tAdd a new product to the warehouse");
            System.out.println("n ID QTY\t\tIncrease quantity of an existing product");
        }

        if(userSession.canAccess(AppView.WAREHOUSE) || userSession.canAccess(AppView.PURCHASE)) {
            System.out.println("fs NAME\t\tSearch warehouse products by name");
        }

        //Show purchase commands only for allowed roles
        if (userSession.canAccess(AppView.PURCHASE)) {
            System.out.println("c\t\tShow cart contents");
            System.out.println("cs NAME\t\tSearch cart items by name");
            System.out.println("a IDX NR \tAdd NR of stock item with index IDX to the cart");
            System.out.println("p\t\tPurchase the shopping cart");
            System.out.println("rc\t\tPrint the receipt of the last purchase");
            System.out.println("r\t\tReset the shopping cart");
        }

        //Show history commands only for allowed roles
        if (userSession.canAccess(AppView.HISTORY)) {
            System.out.println("hi [PAGE]\tShow purchase history (page PAGE, default 1)");
            System.out.println("hf START END [PAGE]\tShow purchases between START and END (yyyy-MM-dd, both days included)");
            System.out.println("rp ID\t\tReprint the receipt of the purchase with number ID");
        }

        //Show team command only for allowed roles
        if (userSession.canAccess(AppView.TEAM)) {
            System.out.println("t\t\tShow team information");
        }

        System.out.println("-------------------------");
    }

    private void processCommand(String command) {
        String[] commandParts = command.split(" ", 5);
        String commandName = commandParts[0].toLowerCase();

        log.debug("User entered command: {}", command);

        if (!hasCommandAccess(commandName)) {
            return;
        }

        dispatchCommand(command, commandName, commandParts);
    }

    private void dispatchCommand(String command, String commandName, String[] commandParts) {
        if (commandName.equals("h")) {
            printUsage();
        } else if (commandName.equals("q")) {
            log.info("SalesSystem CLI shutting down");
            return;
        } else if (commandName.equals("w")) {
            showStock();
        } else if (commandName.equals("s")) {
            changeStatus(commandParts);
        } else if (commandName.equals("c")) {
            showCart();
        } else if (commandName.equals("cs")) {
            searchCart(getSearchName(command));
        } else if (commandName.equals("fs")) {
            findStock(getSearchName(command));
        } else if (commandName.equals("t")) {
            showTeam();
        } else if (commandName.equals("p")) {
            submitPurchase();
        } else if (commandName.equals("r")) {
            cart.cancelCurrentPurchase();
        } else if (commandName.equals("a")) {
            addItemToCart(commandParts);
        } else if (commandName.equals("n")) {
            addProduct(commandParts);
        } else if (commandName.equals("rc")) {
            printLastReceipt();
        } else if (commandName.equals("rp")) {
            reprintReceipt(commandParts);
        } else if (commandName.equals("hi")) {
            showHistory(commandParts);
        } else if (commandName.equals("hf")) {
            showFilteredHistory(commandParts);
        } else {
            log.debug("Unknown command entered: {}", command);
            System.out.println("unknown command");
        }
    }

    private void submitPurchase() {
        try {
            //KAN-200: tell the user that the purchase was saved
            Purchase purchase = cart.submitCurrentPurchase();
            System.out.println("Purchase #" + purchase.getId() + " saved, total " + MoneyCalculator.format(purchase.getTotal()) + " Euro");
        } catch (IllegalArgumentException | SalesSystemException e) {
            System.out.println(e.getMessage());
        }
    }

    private void addItemToCart(String[] commandParts) {
        // KAN-200: show a usage hint instead of "unknown command"
        if (commandParts.length != 3) {
            System.out.println("Usage: a IDX NR");
            return;
        }
        try {
            long idx = Long.parseLong(commandParts[1]);
            int amount = Integer.parseInt(commandParts[2]);

            StockItem item = warehouse.getStockItemById(idx);
            if (item != null) {
                cart.addProduct(item, amount);
            } else {
                System.out.println("no stock item with id " + idx);
            }
        } catch (NumberFormatException e) {
            log.debug("Invalid number in add command: {} {}", commandParts[1], commandParts[2]);
            System.out.println("Product id and amount must be numbers");
        } catch (SalesSystemException | NoSuchElementException e) {
            System.out.println(e.getMessage());
        }
    }

    private void addProduct(String[] commandParts) {
        try {
            if (commandParts.length == 3) {
                warehouse.addQuantityToExistingStockItem(
                        commandParts[1], commandParts[2]);
            } else if (commandParts.length == 5) {
                warehouse.addStockItem(
                        commandParts[4],
                        commandParts[1],
                        commandParts[2],
                        commandParts[3]);
            } else {
                System.out.println("Usage: n ID QTY or n ID PRICE QTY NAME");
                return;
            }

            System.out.println("Product added");
        } catch (SalesSystemException e) {
            System.out.println(e.getMessage());
        }
    }

    private boolean hasCommandAccess(String commandName) {
        AppView requiredView = null;

        if (commandName.equals("fs")) {
            if (!userSession.canAccess(AppView.WAREHOUSE)
                    && !userSession.canAccess(AppView.PURCHASE)) {
                System.out.println("Access denied for role: " + userSession.getCurrentRole());
                return false;
            }
            return true;
        }

        switch (commandName) {
            case "w", "s", "n" -> requiredView = AppView.WAREHOUSE;
            case "c", "cs", "a", "p", "r", "rc" ->
                    requiredView = AppView.PURCHASE;
            case "hi", "hf", "rp" -> requiredView = AppView.HISTORY;
            case "t" -> requiredView = AppView.TEAM;
        }

        if (requiredView != null && !userSession.canAccess(requiredView)) {
            System.out.println("Access denied for role: " + userSession.getCurrentRole());
            log.debug("Access denied: role={}, view={}", userSession.getCurrentRole(), requiredView);
            return false;
        }

        return true;
    }

    private void showTeam() {
        try {
            TeamInfo teamInfo = new TeamInfo();

            System.out.println("-------------------------");
            System.out.println("Team name: " + teamInfo.getTeamName());
            System.out.println("Team leader: " + teamInfo.getTeamLeader());
            System.out.println("Team leader email: " + teamInfo.getTeamLeaderEmail());
            System.out.println("Team members: " + teamInfo.getTeamMembers());
            System.out.println("-------------------------");
        } catch (IllegalStateException e) {
            log.error("Failed to load team information", e);
            System.out.println("Team information is unavailable");
        }
    }

    private void printLastReceipt() {
        // KAN-196: load only the newest purchase instead of the whole history
        Purchase lastPurchase = purchaseHistory.getLastPurchase();
        if (lastPurchase == null) {
            log.debug("Receipt requested, but there are no purchases yet");
            System.out.println("No purchases yet");
            return;
        }
        System.out.println(receiptGenerator.createReceipt(lastPurchase));
    }

    private void reprintReceipt(String[] commandParts) {
        if (commandParts.length != 2) {
            System.out.println("Usage: rp ID");
            return;
        }
        long id;
        try {
            id = Long.parseLong(commandParts[1]);
        } catch (NumberFormatException e) {
            log.debug("Invalid purchase number for reprint: {}", commandParts[1]);
            System.out.println("Purchase number must be a number");
            return;
        }
        Purchase purchase = purchaseHistory.getPurchase(id);
        if (purchase == null) {
            log.debug("Reprint requested for unknown purchase {}", id);
            System.out.println("No purchase with number " + id);
            return;
        }
        System.out.println(receiptGenerator.createReceipt(purchase));
    }

    /**
     * Command "hi [PAGE]": shows all purchases, one page at a time.
     */
    private void showHistory(String[] commandParts) {
        if (commandParts.length > 2) {
            System.out.println("Usage: hi [PAGE]");
            return;
        }
        Integer page = parsePageNumber(commandParts, 1);
        if (page == null) {
            return;
        }
        printPurchasePage(purchaseHistory.getPurchases(), page);
    }

    /**
     * Command "hf START END [PAGE]": shows purchases between two dates, both days included.
     */
    private void showFilteredHistory(String[] commandParts) {
        if (commandParts.length < 3 || commandParts.length > 4) {
            System.out.println("Usage: hf START END [PAGE]   (dates as yyyy-MM-dd)");
            return;
        }
        LocalDate start;
        LocalDate end;
        try {
            start = LocalDate.parse(commandParts[1]);
            end = LocalDate.parse(commandParts[2]);
        } catch (DateTimeParseException e) {
            log.debug("Invalid date in history filter: {} {}", commandParts[1], commandParts[2]);
            System.out.println("Dates must be in format yyyy-MM-dd, e.g. 2026-10-29");
            return;
        }
        Integer page = parsePageNumber(commandParts, 3);
        if (page == null) {
            return;
        }
        List<Purchase> filtered;
        try {
            filtered = purchaseHistory.filterByDateRange(start, end);
        } catch (SalesSystemException e) {
            System.out.println(e.getMessage());
            return;
        }
        printPurchasePage(filtered, page);
    }

    /**
     * Reads the optional page number from commandParts[index]. Returns 1 if it is missing,
     * or null (after printing an error) if it is not a number.
     */
    private Integer parsePageNumber(String[] commandParts, int index) {
        if (commandParts.length <= index) {
            return 1;
        }
        try {
            return Integer.parseInt(commandParts[index]);
        } catch (NumberFormatException e) {
            log.debug("Invalid page number: {}", commandParts[index]);
            System.out.println("Page must be a number");
            return null;
        }
    }

    /**
     * Prints one page (numbered from 1) of the given purchases.
     */
    private void printPurchasePage(List<Purchase> purchases, int pageNumber) {
        int pageCount = purchaseHistory.getPageCount(purchases);
        List<Purchase> page;
        try {
            page = purchaseHistory.getPage(purchases, pageNumber - 1);
        } catch (SalesSystemException e) {
            System.out.println("Page " + pageNumber + " does not exist (pages: 1-" + pageCount + ")");
            return;
        }
        System.out.println("-------------------------");
        for (Purchase purchase : page) {
            System.out.println("#" + purchase.getId() + " " + purchase.getDate() + " "
                    + purchase.getTime().format(TIME_FORMAT) + " " + MoneyCalculator.format(purchase.getTotal()) + " Euro");
        }
        if (page.isEmpty()) {
            System.out.println("\tNothing");
        }
        System.out.println("Page " + pageNumber + " of " + pageCount);
        System.out.println("-------------------------");
    }

}