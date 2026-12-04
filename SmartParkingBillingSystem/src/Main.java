import controller.ParkingController;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import model.ParkingSlot;
import model.ParkingSlot.ZoneType;
import model.Ticket;
import model.Vehicle;
import view.TerminalView;

/**
 * Entry point and interactive command-line interface for the Smart Parking
 * Billing System. Connects user terminal input to the controller and
 * view layers while maintaining active parking tickets.
 */
public class Main {
  // Single shared scanner for System.in so closing it only happens on application exit
  private static final Scanner scanner = new Scanner(System.in);
  private static final List<Ticket> activeTickets = new ArrayList<>();
  private static final TerminalView view = new TerminalView();
  private static final ParkingController controller = new ParkingController();
  private static int lotTicketCounter = 1;

  /**
   * Starts the terminal application and runs the main menu loop until exit.
   *
   * @param args command-line arguments (unused)
   */
  public static void main(String[] args) {
    view.displayWelcomeBanner();

    boolean running = true;
    while (running) {
      System.out.println("\n==========================================");
      System.out.println("               MAIN MENU                  ");
      System.out.println("==========================================");
      System.out.println("1. Issue a New Parking Ticket");
      System.out.println("2. Extend an Existing Ticket (By Plate)");
      System.out.println("3. View Parking Lots & Rates");
      System.out.println("4. Exit System");
      System.out.print("Choose an option (1-4): ");

      String choice = scanner.nextLine().trim();

      switch (choice) {
        case "1" -> issueNewTicket();
        case "2" -> extendTicketByPlate();
        case "3" -> viewAllLots();
        case "4" -> {
          running = false;
          System.out.println("\nExiting Smart Parking Billing System. Goodbye!\n");
        }
        default -> view.displayError("Invalid menu choice. Please select an option between 1 and 4.");
      }
    }

    scanner.close();
  }

  /**
   * Prompts the user for a license plate, parking lot type, and duration option,
   * then issues a ticket through {@link ParkingController} and displays the receipt.
   */
  private static void issueNewTicket() {
    try {
      System.out.print("\nEnter License Plate (3-7 alphanumeric characters): ");
      String plateInput = scanner.nextLine();
      Vehicle vehicle = new Vehicle(plateInput);

      System.out.println("\n--- Select Parking Lot Type ---\n");
      System.out.println("1. Standard");
      System.out.println("2. Economy (Distant)");
      System.out.println("3. Plug-in");
      System.out.println("4. Underground");
      System.out.print("Choose lot type (1-4): ");

      String lotChoice = scanner.nextLine().trim();
      ZoneType selectedZone = switch (lotChoice) {
        case "1" -> ZoneType.surface;
        case "2" -> ZoneType.economy;
        case "3" -> ZoneType.plugin;
        case "4" -> ZoneType.underground;
        default -> throw new IllegalArgumentException("Invalid parking lot selection. Please choose 1-4.");
      };

      ParkingSlot assignedLotSlot = createLotReference(selectedZone);
      double duration = promptDurationSelection(assignedLotSlot);

      Ticket ticket = controller.issueTicket(vehicle, assignedLotSlot, duration);
      activeTickets.removeIf(t -> t.getVehicle().getLicensePlate().equalsIgnoreCase(vehicle.getLicensePlate()));
      activeTickets.add(ticket);
      view.displayReceipt(ticket);

    } catch (NumberFormatException e) {
      view.displayError("Please enter a valid numeric value.");
    } catch (Exception e) {
      view.displayError(e.getMessage());
    }
  }

  /**
   * Looks up an active ticket by license plate to support cross-zone extensions
   * with no upper duration limit, then prints the updated receipt showing initial
   * and extension amounts paid and parked times.
   */
  private static void extendTicketByPlate() {
    if (activeTickets.isEmpty()) {
      view.displayError("No active parking tickets found in the system.");
      return;
    }

    try {
      System.out.print("\nEnter your License Plate to locate active ticket: ");
      String plateQuery = scanner.nextLine().trim().toUpperCase();

      Ticket matchedTicket = null;
      for (Ticket t : activeTickets) {
        if (t.getVehicle().getLicensePlate().equalsIgnoreCase(plateQuery)) {
          matchedTicket = t;
          break;
        }
      }

      if (matchedTicket == null) {
        view.displayError("No active ticket found for license plate: " + plateQuery);
        return;
      }

      System.out.println("Found active ticket [" + matchedTicket.getTicketId() + "] " +
                         "(Current duration: " + formatHours(matchedTicket.getDurationHours()) + ").");

      double addHours = promptDurationSelection(matchedTicket.getSlot());

      controller.extendTicket(matchedTicket, addHours);
      System.out.println("\n[SUCCESS] Ticket extended successfully!");
      view.displayReceipt(matchedTicket);

    } catch (NumberFormatException e) {
      view.displayError("Please enter a valid numeric value.");
    } catch (Exception e) {
      view.displayError(e.getMessage());
    }
  }

  /**
   * Displays durations from 0.5 hours to 8 hours in 0.5-hour increments along
   * with the exact price for the selected lot, and returns the chosen duration.
   */
  private static double promptDurationSelection(ParkingSlot slot) {
    System.out.println("\n--- Select Duration ---\n");
    for (int i = 1; i <= 16; i++) {
      double hours = i * 0.5;
      double price = controller.calculateFee(slot.getZoneType(), hours, slot.hasElectricalPlug());
      System.out.println(i + ". " + formatHours(hours) + " ($" + String.format("%.2f", price) + ")");
    }
    System.out.print("Select duration option (1-16): ");
    int option = Integer.parseInt(scanner.nextLine().trim());
    if (option < 1 || option > 16) {
      throw new IllegalArgumentException("Invalid duration option. Please select between 1 and 16.");
    }
    return option * 0.5;
  }

  /**
   * Creates an un-capped lot reference object for the selected parking lot type.
   */
  private static ParkingSlot createLotReference(ZoneType zoneType) {
    String prefix = switch (zoneType) {
      case surface -> "ST";
      case economy -> "EC";
      case plugin -> "PL";
      case underground -> "UG";
    };
    boolean hasPlug = (zoneType == ZoneType.plugin);
    return new ParkingSlot(String.format("%s-%03d", prefix, lotTicketCounter++), zoneType, hasPlug, 8);
  }

  private static String formatHours(double hours) {
    if (hours == (long) hours) {
      long whole = (long) hours;
      return whole + (whole == 1 ? " hour" : " hours");
    }
    return hours + " hours";
  }

  /**
   * Prints the available parking lot categories, hourly rates, and duration limits.
   */
  private static void viewAllLots() {
    System.out.println("\n--- PARKING LOTS & RATES ---\n");
    System.out.println("1. Standard (3.00$ per hour) - Min 0.5 hours to Max 8 hours");
    System.out.println("2. Economy (2.00$ per hour) - Min 0.5 hours to Max 8 hours");
    System.out.println("3. Plug-in (4.00$ per hour) - Min 0.5 hours to Max 8 hours");
    System.out.println("4. Underground (5.00$ per hour) - Min 0.5 hours to Max 8 hours");
  }
}