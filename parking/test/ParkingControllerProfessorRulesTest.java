import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import controller.ParkingController;
import model.ParkingSlot;
import model.ParkingSlot.SlotState;
import model.ParkingSlot.ZoneType;
import model.Ticket;
import model.Vehicle;

/**
 * Requirements-level JUnit 5 tests for the professor-approved parking rules.
 *
 * These tests deliberately use double duration values because 0.5 hours is a
 * specified valid boundary. Before running this suite, refactor the parking
 * API so calculateFee(...), issueTicket(...), Ticket.durationHours, and the
 * terminal duration input accept double values.
 *
 * Project terminology note: ZoneType.surface represents the "Standard" lot.
 */
class ParkingControllerProfessorRulesTest {

    private static final double DELTA = 0.0001;
    private final ParkingController controller = new ParkingController();

    static Stream<Arguments> professorPricingBoundaries() {
        return Stream.of(
            Arguments.of("Standard / minimum 0.5 h", ZoneType.surface, false, 0.5, 1.50),
            Arguments.of("Standard / normal 1 h", ZoneType.surface, false, 1.0, 3.00),
            Arguments.of("Standard / maximum 8 h", ZoneType.surface, false, 8.0, 24.00),
            Arguments.of("Economy / minimum 0.5 h", ZoneType.economy, false, 0.5, 1.00),
            Arguments.of("Economy / normal 1 h", ZoneType.economy, false, 1.0, 2.00),
            Arguments.of("Economy / maximum 8 h", ZoneType.economy, false, 8.0, 16.00),
            Arguments.of("Plug-in / minimum 0.5 h", ZoneType.plugin, true, 0.5, 2.00),
            Arguments.of("Plug-in / normal 1 h", ZoneType.plugin, true, 1.0, 4.00),
            Arguments.of("Plug-in / maximum 8 h", ZoneType.plugin, true, 8.0, 32.00),
            Arguments.of("Underground / minimum 0.5 h", ZoneType.underground, false, 0.5, 2.50),
            Arguments.of("Underground / normal 1 h", ZoneType.underground, false, 1.0, 5.00),
            Arguments.of("Underground / maximum 8 h", ZoneType.underground, false, 8.0, 40.00)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("professorPricingBoundaries")
    void CalculateFee_ProfessorRateAndBoundary_ReturnsExpectedFee(
            String ignoredCaseName,
            ZoneType zone,
            boolean usesPlug,
            double hours,
            double expectedFee) {

        assertEquals(expectedFee, controller.calculateFee(zone, hours, usesPlug), DELTA);
    }

    static Stream<Arguments> validDurationBoundaries() {
        return Stream.of(
            Arguments.of(ZoneType.surface, false, 0.5),
            Arguments.of(ZoneType.surface, false, 8.0),
            Arguments.of(ZoneType.economy, false, 0.5),
            Arguments.of(ZoneType.economy, false, 8.0),
            Arguments.of(ZoneType.plugin, true, 0.5),
            Arguments.of(ZoneType.plugin, true, 8.0),
            Arguments.of(ZoneType.underground, false, 0.5),
            Arguments.of(ZoneType.underground, false, 8.0)
        );
    }

    @ParameterizedTest(name = "{0} accepts {2} hours")
    @MethodSource("validDurationBoundaries")
    void IssueTicket_DurationAtApprovedBoundary_CreatesTicket(
            ZoneType zone,
            boolean hasPlug,
            double hours) {

        ParkingSlot slot = createEightHourSlot(zone, hasPlug);
        Ticket ticket = controller.issueTicket(new Vehicle("ABC123"), slot, hours);

        assertEquals(hours, ticket.getDurationHours(), DELTA);
    }

    @Test
    void IssueTicket_DurationBelowMinimum_ThrowsIllegalArgumentException() {
        ParkingSlot slot = createEightHourSlot(ZoneType.surface, false);

        assertThrows(IllegalArgumentException.class,
                () -> controller.issueTicket(new Vehicle("ABC123"), slot, 0.49));
    }

    @Test
    void IssueTicket_ZeroDuration_ThrowsIllegalArgumentException() {
        ParkingSlot slot = createEightHourSlot(ZoneType.economy, false);

        assertThrows(IllegalArgumentException.class,
                () -> controller.issueTicket(new Vehicle("ABC123"), slot, 0.0));
    }

    @Test
    void IssueTicket_DurationAboveMaximum_ThrowsIllegalArgumentException() {
        ParkingSlot slot = createEightHourSlot(ZoneType.plugin, true);

        assertThrows(IllegalArgumentException.class,
                () -> controller.issueTicket(new Vehicle("ABC123"), slot, 8.01));
    }

    @Test
    void IssueTicket_ValidApprovedDuration_MarksAssignedSlotOccupied() {
        ParkingSlot slot = createEightHourSlot(ZoneType.underground, false);

        controller.issueTicket(new Vehicle("ABC123"), slot, 4.0);

        assertEquals(SlotState.occupied, slot.getState());
    }

    @Test
    void IssueTicket_OccupiedSlot_ThrowsIllegalStateException() {
        ParkingSlot slot = createEightHourSlot(ZoneType.economy, false);
        controller.issueTicket(new Vehicle("ABC123"), slot, 1.0);

        assertThrows(IllegalStateException.class,
                () -> controller.issueTicket(new Vehicle("XYZ789"), slot, 1.0));
    }

    @Test
    void ReleaseSlot_OccupiedSlot_SetsStateToEmpty() {
        ParkingSlot slot = createEightHourSlot(ZoneType.surface, false);
        slot.setState(SlotState.occupied);

        controller.releaseSlot(slot);

        assertEquals(SlotState.empty, slot.getState());
    }

    @Test
    void IssueTicket_PluginMinimumDuration_AssociatesInputsAndCorrectFee() {
        Vehicle vehicle = new Vehicle("ABC123");
        ParkingSlot slot = createEightHourSlot(ZoneType.plugin, true);

        Ticket ticket = controller.issueTicket(vehicle, slot, 0.5);

        assertEquals(2.00, ticket.getCalculatedFee(), DELTA);
        assertEquals(vehicle, ticket.getVehicle());
        assertEquals(slot, ticket.getSlot());
    }

    @Test
    void Vehicle_IsValidPlate_ThreeAlphanumericCharacters_ReturnsTrue() {
        assertTrue(Vehicle.isValidPlate("A1B"));
    }

    @Test
    void Vehicle_IsValidPlate_SevenAlphanumericCharacters_ReturnsTrue() {
        assertTrue(Vehicle.isValidPlate("ABC1234"));
    }

    @Test
    void Vehicle_IsValidPlate_TwoCharacters_ReturnsFalse() {
        assertFalse(Vehicle.isValidPlate("A1"));
    }

    @Test
    void Vehicle_IsValidPlate_EightCharacters_ReturnsFalse() {
        assertFalse(Vehicle.isValidPlate("ABC12345"));
    }

    @Test
    void Vehicle_IsValidPlate_SpecialCharacter_ReturnsFalse() {
        assertFalse(Vehicle.isValidPlate("AB-123"));
    }

    @Test
    void Vehicle_ValidLowercasePlate_NormalizesToUppercase() {
        Vehicle vehicle = new Vehicle("abc123");

        assertEquals("ABC123", vehicle.getLicensePlate());
    }

    private ParkingSlot createEightHourSlot(ZoneType zone, boolean hasPlug) {
        return new ParkingSlot("TEST-" + zone.name(), zone, hasPlug, 8);
    }
}
