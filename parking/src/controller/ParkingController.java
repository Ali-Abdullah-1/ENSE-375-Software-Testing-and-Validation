package controller;

import java.util.UUID;
import model.ParkingSlot;
import model.Ticket;
import model.Vehicle;

/**
 * Controller component of the Smart Parking Billing System MVC architecture.
 * Coordinates parking fee calculations, ticket issuance, cross-zone duration
 * extensions, and parking slot state transitions.
 */
public class ParkingController {
  /**
   * Calculates the parking fee based on zone, number of hours and plug usage.
   * 
   * @param zoneType the parking zone tier (underground, surface, plugin, economy)
   * @param durationHours total duration in hours (must be >= 0.5)
   * @param usePlug {@code true} if using electrical plug
   * 
   * @return total calculated fee in dollars
   * 
   * @throws IllegalArgumentException if duration is less than 0.5 hours
   */
  public double calculateFee(ParkingSlot.ZoneType zoneType, double durationHours, boolean usePlug) {
    if (durationHours < 0.5) {
      throw new IllegalArgumentException("Duration must be at least 0.5 hours.");
    }

    double baseRatePerHour = switch (zoneType) {
      case underground -> 5.00;
      case surface -> 3.00;
      case economy -> 2.00;
      case plugin -> 4.00;
    };

    double total = baseRatePerHour * durationHours;

    if (usePlug && zoneType != ParkingSlot.ZoneType.plugin) {
      total += 1.00 * durationHours;
    }

    return total;
  }

  /**
   * Creates new ticket for the given vehicle for a period of time and in the specified slot
   * and marks the slot as occupied.
   * 
   * @param vehicle the vehicle to be parked
   * @param slot the slot where the vehicle will be parked
   * @param durationHours the duration the ticket is to last in hours (0.5 to max duration)
   * 
   * @return a new ticket object
   * 
   * @throws IllegalStateException if slot is not empty
   * @throws IllegalArgumentException if duration is below 0.5 or greater than the slot's max duration hours
   */
  public Ticket issueTicket(Vehicle vehicle, ParkingSlot slot, double durationHours) {
    if (slot.getState() != ParkingSlot.SlotState.empty) {
      throw new IllegalStateException("Parking slot is not available.");
    }

    if (durationHours < 0.5) {
      throw new IllegalArgumentException("Duration must be at least 0.5 hours.");
    }

    if (durationHours > slot.getMaxDurationHours()) {
      throw new IllegalArgumentException("Duration exceeds the maximum limit for this zone (" + slot.getMaxDurationHours() + " hours).");
    }

    boolean usePlug = slot.hasElectricalPlug();
    double fee = calculateFee(slot.getZoneType(), durationHours, usePlug);
    slot.setState(ParkingSlot.SlotState.occupied);

    String ticketId = "TKT-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    return new Ticket(ticketId, vehicle, slot, durationHours, fee);
  }

  /**
   * Extends the duration of an existing ticket by specified number of additional hours
   * and recalculates its fee with no upper extension limit.
   * 
   * @param ticket the ticket for which the duration is to be extended
   * @param additionalHours the number of hours to extend by (must be >= 0.5)
   * 
   * @throws IllegalArgumentException if additional hours < 0.5
   */
  public void extendTicket(Ticket ticket, double additionalHours) {
    if (additionalHours < 0.5) {
      throw new IllegalArgumentException("Additional hours must be at least 0.5 hours.");
    }

    ParkingSlot slot = ticket.getSlot();
    double newTotalDuration = ticket.getDurationHours() + additionalHours;

    ticket.setDurationHours(newTotalDuration);
    ticket.setExtendedDurationHours(newTotalDuration - ticket.getInitialDurationHours());
    double updatedFee = calculateFee(slot.getZoneType(), newTotalDuration, slot.hasElectricalPlug());
    ticket.setCalculatedFee(updatedFee);
    ticket.setExtensionPaid(updatedFee - ticket.getInitialPaid());
  }

  /**
   * Sets the state of the given slot to empty.
   * @param slot the slot to release
   */
  public void releaseSlot(ParkingSlot slot) {
    slot.setState(ParkingSlot.SlotState.empty);
  }
}