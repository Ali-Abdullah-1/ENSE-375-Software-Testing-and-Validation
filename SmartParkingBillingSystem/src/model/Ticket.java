package model;

import java.time.LocalDateTime;

/**
 * Model component representing a parking ticket in the Smart Parking Billing
 * System. Stores ticket identification, associated vehicle and parking
 * slot references, start timestamp, parking duration, and calculated fee.
 */
public class Ticket {

  private final String ticketId;
  private final Vehicle vehicle;
  private final ParkingSlot slot;
  private final LocalDateTime startTime;
  private double durationHours;
  private final double initialDurationHours;
  private double extendedDurationHours;
  private double calculatedFee;
  private double initialPaid;
  private double extensionPaid;

  /**
   * Constructs a new Ticket with its start time set to the current timestamp.
   *
   * @param ticketId      unique identifier for the ticket
   * @param vehicle       vehicle associated with this ticket
   * @param slot          parking slot assigned to the vehicle
   * @param durationHours initial parking duration in hours
   * @param calculatedFee initial calculated parking fee in dollars
   */
  public Ticket(String ticketId, Vehicle vehicle, ParkingSlot slot, double durationHours, double calculatedFee) {
    this.ticketId = ticketId;
    this.vehicle = vehicle;
    this.slot = slot;
    this.startTime = LocalDateTime.now();
    this.durationHours = durationHours;
    this.initialDurationHours = durationHours;
    this.extendedDurationHours = 0.0;
    this.calculatedFee = calculatedFee;
    this.initialPaid = calculatedFee;
    this.extensionPaid = 0.0;
  }

  /**
   * Returns the unique ticket ID.
   *
   * @return the ticket ID
   */
  public String getTicketId() {
    return ticketId;
  }

  /**
   * Returns the vehicle associated with this ticket.
   *
   * @return the {@link Vehicle} object
   */
  public Vehicle getVehicle() {
    return vehicle;
  }

  /**
   * Returns the parking slot assigned to this ticket.
   *
   * @return the {@link ParkingSlot} object
   */
  public ParkingSlot getSlot() {
    return slot;
  }

  /**
   * Returns the timestamp when this ticket was created.
   *
   * @return the start time as a {@link LocalDateTime}
   */
  public LocalDateTime getStartTime() {
    return startTime;
  }

  /**
   * Returns the current parking duration for this ticket in hours.
   *
   * @return duration in hours
   */
  public double getDurationHours() {
    return durationHours;
  }

  /**
   * Updates the parking duration for this ticket in hours.
   *
   * @param durationHours the new duration in hours
   */
  public void setDurationHours(double durationHours) {
    this.durationHours = durationHours;
  }

  /**
   * Returns the initial parking duration when the ticket was first issued.
   *
   * @return initial duration in hours
   */
  public double getInitialDurationHours() {
    return initialDurationHours;
  }

  /**
   * Returns the cumulative extended parking duration in hours.
   *
   * @return extended duration in hours
   */
  public double getExtendedDurationHours() {
    return extendedDurationHours;
  }

  /**
   * Updates the cumulative extended parking duration in hours.
   *
   * @param extendedDurationHours the updated extended duration in hours
   */
  public void setExtendedDurationHours(double extendedDurationHours) {
    this.extendedDurationHours = extendedDurationHours;
  }

  /**
   * Returns the total calculated fee for this ticket in dollars.
   *
   * @return calculated fee
   */
  public double getCalculatedFee() {
    return calculatedFee;
  }

  /**
   * Updates the total calculated fee for this ticket in dollars.
   *
   * @param calculatedFee the updated fee amount
   */
  public void setCalculatedFee(double calculatedFee) {
    this.calculatedFee = calculatedFee;
  }

  /**
   * Returns the initial amount paid when the ticket was first issued.
   *
   * @return initial paid amount in dollars
   */
  public double getInitialPaid() {
    return initialPaid;
  }

  /**
   * Returns the cumulative amount paid for ticket extensions.
   *
   * @return extension paid amount in dollars
   */
  public double getExtensionPaid() {
    return extensionPaid;
  }

  /**
   * Updates the cumulative amount paid for ticket extensions.
   *
   * @param extensionPaid the updated extension fee amount in dollars
   */
  public void setExtensionPaid(double extensionPaid) {
    this.extensionPaid = extensionPaid;
  }
}