package view;

import model.Ticket;

/**
 * View component of the Smart Parking Billing System MVC architecture.
 * Handles command-line output formatting, including the welcome banner, parking
 * ticket receipts, and error messages, without embedding business logic.
 */
public class TerminalView {

  /**
   * Prints the welcome banner for the Smart Parking Billing System to standard output.
   */
  public void displayWelcomeBanner() {
    System.out.println("\n==========================================");
    System.out.println("   Smart Parking Billing System (SPBS)    ");
    System.out.println("==========================================");
  }

  /**
   * Prints a formatted receipt containing ticket, vehicle, zone, duration,
   * and total fee details for the given ticket.
   *
   * @param ticket the parking ticket whose details should be displayed
   */
  public void displayReceipt(Ticket ticket) {
    System.out.println("\n--- PARKING TICKET RECEIPT ---");
    System.out.println("Ticket ID     : " + ticket.getTicketId());
    System.out.println("License Plate : " + ticket.getVehicle().getLicensePlate());
    System.out.println("Parking Lot   : " + formatZoneName(ticket.getSlot().getZoneType().name()));
    if (ticket.getExtendedDurationHours() > 0) {
      System.out.println("Initial Time  : " + formatHours(ticket.getInitialDurationHours()));
      System.out.println("Extended Time : " + formatHours(ticket.getExtendedDurationHours()));
      System.out.println("Duration      : Parking valid for " + formatHours(ticket.getDurationHours()));
      System.out.println("Initial Paid  : $" + String.format("%.2f", ticket.getInitialPaid()));
      System.out.println("Extension Paid: $" + String.format("%.2f", ticket.getExtensionPaid()));
    } else {
      System.out.println("Duration      : Parking valid for " + formatHours(ticket.getDurationHours()));
    }
    System.out.println("Total Fee     : $" + String.format("%.2f", ticket.getCalculatedFee()));
    System.out.println("------------------------------");
  }

  /**
   * Prints a formatted error message to standard output.
   *
   * @param message the error message to display
   */
  public void displayError(String message) {
    System.out.println("\n[ERROR] " + message);
  }

  private String formatZoneName(String rawZone) {
    return switch (rawZone) {
      case "surface" -> "Standard";
      case "economy" -> "Economy (Distant)";
      case "plugin" -> "Plug-in";
      case "underground" -> "Underground";
      default -> rawZone;
    };
  }

  private String formatHours(double hours) {
    if (hours == (long) hours) {
      long whole = (long) hours;
      return whole + (whole == 1 ? " hour" : " hours");
    }
    return hours + " hours";
  }
}