
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import controller.ParkingController;
import model.ParkingSlot.ZoneType;
import model.ParkingSlot;
import model.Vehicle;
import model.Ticket;


public class ParkingControllerTest {
    @Test
void testUndergroundParkingFee() {
    ParkingController controller = new ParkingController();

    double actualFee = controller.calculateFee(
        ZoneType.underground,
        2,
        false
    );

    assertEquals(10.00, actualFee, 0.001);
}
    @Test
void testZeroDuration() {
    ParkingController controller = new ParkingController();

    assertThrows(IllegalArgumentException.class, () -> {
        controller.calculateFee(
            ZoneType.underground,
            0,
            false
        );
    });
}

@Test
void testNegativeDuration() {
    ParkingController controller = new ParkingController();

    assertThrows(IllegalArgumentException.class, () -> {
        controller.calculateFee(
            ZoneType.underground,
            -1,
            false
        );
    });
}


@Test
void testCannotIssueTicketForOccupiedSlot() {
    ParkingController controller = new ParkingController();

    Vehicle firstVehicle = new Vehicle("ABC123");
    Vehicle secondVehicle = new Vehicle("XYZ789");

    ParkingSlot slot = new ParkingSlot(
        "UG-01",
        ZoneType.underground,
        false,
        4
    );

    // First vehicle occupies the slot
    controller.issueTicket(firstVehicle, slot, 2);

    // Second vehicle attempts to occupy the same slot
    assertThrows(IllegalStateException.class, () -> {
        controller.issueTicket(secondVehicle, slot, 2);
    });

    // Verify the slot remains occupied
    assertEquals(ParkingSlot.SlotState.occupied, slot.getState());
}


@Test
void testTicketAtMaximumDuration() {
    ParkingController controller = new ParkingController();
    Vehicle vehicle = new Vehicle("ABC123");

    ParkingSlot slot = new ParkingSlot(
        "UG-01",
        ZoneType.underground,
        false,
        8
    );

    Ticket ticket = controller.issueTicket(vehicle, slot, 8);

    assertNotNull(ticket);
    assertEquals(8, ticket.getDurationHours());
    assertEquals(40.00, ticket.getCalculatedFee(), 0.001);
    assertEquals(ParkingSlot.SlotState.occupied, slot.getState());
}



@Test
void testTicketExceedingMaximumDuration() {
    ParkingController controller = new ParkingController();
    Vehicle vehicle = new Vehicle("ABC123");

    ParkingSlot slot = new ParkingSlot(
        "UG-01",
        ZoneType.underground,
        false,
        8
    );

    assertThrows(IllegalArgumentException.class, () -> {
        controller.issueTicket(vehicle, slot, 9);
    });

    // Rejected ticket should leave slot empty
    assertEquals(ParkingSlot.SlotState.empty, slot.getState());
}


@Test
void testSuccessfulTicketExtension() {
    ParkingController controller = new ParkingController();

    Vehicle vehicle = new Vehicle("ABC123");

    ParkingSlot slot = new ParkingSlot(
        "UG-01",
        ZoneType.underground,
        false,
        4
    );

    // Issue an initial 2-hour ticket
    Ticket ticket = controller.issueTicket(vehicle, slot, 2);

    // Extend the ticket by 1 hour
    controller.extendTicket(ticket, 1);

    // Verify the updated duration
    assertEquals(3, ticket.getDurationHours());

    // Verify the updated total fee
    assertEquals(15.00, ticket.getCalculatedFee(), 0.001);

    // Verify that the slot remains occupied
    assertEquals(ParkingSlot.SlotState.occupied, slot.getState());
}



@Test
void testZeroHourExtension() {
    ParkingController controller = new ParkingController();

    Vehicle vehicle = new Vehicle("ABC123");

    ParkingSlot slot = new ParkingSlot(
        "UG-01",
        ZoneType.underground,
        false,
        4
    );

    Ticket ticket = controller.issueTicket(vehicle, slot, 2);

    // Zero additional hours should be rejected
    assertThrows(IllegalArgumentException.class, () -> {
        controller.extendTicket(ticket, 0);
    });

    // Original ticket information should remain unchanged
    assertEquals(2, ticket.getDurationHours());
    assertEquals(7.00, ticket.getCalculatedFee(), 0.001);
}

@Test
void testNegativeHourExtension() {
    ParkingController controller = new ParkingController();

    Vehicle vehicle = new Vehicle("ABC123");

    ParkingSlot slot = new ParkingSlot(
        "UG-01",
        ZoneType.underground,
        false,
        4
    );

    Ticket ticket = controller.issueTicket(vehicle, slot, 2);

    // Negative additional hours should be rejected
    assertThrows(IllegalArgumentException.class, () -> {
        controller.extendTicket(ticket, -1);
    });

    // Original ticket information should remain unchanged
    assertEquals(2, ticket.getDurationHours());
    assertEquals(7.00, ticket.getCalculatedFee(), 0.001);
}
 
@Test
void testReleaseOccupiedParkingSlot() {
    ParkingController controller = new ParkingController();

    Vehicle vehicle = new Vehicle("ABC123");

    ParkingSlot slot = new ParkingSlot(
        "UG-01",
        ZoneType.underground,
        false,
        4
    );

    // First, issue a ticket and occupy the slot
    controller.issueTicket(vehicle, slot, 2);

    // Verify the slot is occupied
    assertEquals(
        ParkingSlot.SlotState.occupied,
        slot.getState()
    );

    // Release the parking slot
    controller.releaseSlot(slot);

    // Verify the slot becomes empty
    assertEquals(
        ParkingSlot.SlotState.empty,
        slot.getState()
    );
}

@ParameterizedTest
@CsvSource({
    "surface, 2, false, 6.00",
    "economy, 2, false, 4.00",
    "plugin, 2, true, 8.00",
    "underground, 2, false, 10.00"
})
void testProfessorApprovedParkingRates(
        ZoneType zone,
        int hours,
        boolean usePlug,
        double expectedFee) {

    ParkingController controller = new ParkingController();

    double actualFee = controller.calculateFee(
        zone,
        hours,
        usePlug
    );

    assertEquals(expectedFee, actualFee, 0.001);
}

   
}
