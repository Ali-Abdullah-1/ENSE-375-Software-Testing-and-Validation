import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import controller.ParkingController;
import model.ParkingSlot;
import model.ParkingSlot.SlotState;
import model.ParkingSlot.ZoneType;
import model.Ticket;
import model.Vehicle;
import view.TerminalView;

/**
 * Comprehensive JUnit 5 Test Suite for the Smart Parking Billing System (SPBS).
 * Organized into 8 clearly labeled sections matching all ENSE 375 testing requirements:
 * 1. Path Testing (White-Box)
 * 2. Data Flow Testing (White-Box)
 * 3. Integration Testing
 * 4. Boundary Value Testing (Black-Box)
 * 5. Equivalence Class Testing (Black-Box)
 * 6. Decision Table Testing (Black-Box)
 * 7. State Transition Testing (Black-Box)
 * 8. Use Case Testing (Black-Box)
 */
public class ParkingTests {

    private static final double DELTA = 0.0001;
    private final ParkingController controller = new ParkingController();

    // =========================================================================
    // 1. PATH TESTING (White-Box Control Flow Coverage)
    // Target Function: ParkingController.calculateFee(...) & issueTicket(...)
    // =========================================================================
    @Nested
    @DisplayName("1. Path Testing (White-Box)")
    class PathTesting {

        // Path P1: durationHours < 0.5 -> throws IllegalArgumentException immediately
        @Test
        @DisplayName("Path P1: Duration below 0.5h throws IllegalArgumentException")
        void testPath1_DurationBelowMinimum() {
            assertThrows(IllegalArgumentException.class, () -> {
                controller.calculateFee(ZoneType.surface, 0.0, false);
            });
            assertThrows(IllegalArgumentException.class, () -> {
                controller.calculateFee(ZoneType.underground, -1.5, false);
            });
        }

        // Path P2: durationHours >= 0.5, switch selects zone rate, usePlug == false -> returns baseRate * duration
        @Test
        @DisplayName("Path P2: Valid duration across zones without extra plug surcharge")
        void testPath2_ValidDurationWithoutExtraPlugSurcharge() {
            assertEquals(6.00, controller.calculateFee(ZoneType.surface, 2.0, false), DELTA);
            assertEquals(4.00, controller.calculateFee(ZoneType.economy, 2.0, false), DELTA);
            assertEquals(10.00, controller.calculateFee(ZoneType.underground, 2.0, false), DELTA);
        }

        // Path P3: durationHours >= 0.5, zone == plugin, usePlug == true -> switch uses $4.00/hr, skips duplicate +$1.00 branch
        @Test
        @DisplayName("Path P3: Plug-in zone with usePlug=true uses $4.00/hr without double-charging")
        void testPath3_PluginZoneWithPlugEnabled() {
            assertEquals(8.00, controller.calculateFee(ZoneType.plugin, 2.0, true), DELTA);
        }

        // Path P4: durationHours >= 0.5, zone != plugin, usePlug == true -> enters surcharge branch (+$1.00/hr)
        @Test
        @DisplayName("Path P4: Non-plugin zone with electrical plug adds $1.00/hr surcharge")
        void testPath4_NonPluginZoneWithExternalPlugSurcharge() {
            assertEquals(8.00, controller.calculateFee(ZoneType.surface, 2.0, true), DELTA);
        }
    }

    // =========================================================================
    // 2. DATA FLOW TESTING (White-Box Def-Use Chain Coverage)
    // Target Function: ParkingController.extendTicket(...) & Ticket state tracking
    // =========================================================================
    @Nested
    @DisplayName("2. Data Flow Testing (White-Box)")
    class DataFlowTesting {

        // Traces def-use chains for:
        // - durationHours (defined in Ticket constructor, read & redefined in extendTicket)
        // - extendedDurationHours (defined 0.0, redefined as newTotalDuration - initialDurationHours)
        // - initialPaid (defined in Ticket constructor, read in extendTicket)
        // - updatedFee & extensionPaid (defined in extendTicket, stored on Ticket)
        @Test
        @DisplayName("DU-Chain 1: Initial purchase followed by multi-hour extension past 8h cap")
        void testDataFlow_InitialPurchaseAndExtensionDefUseChains() {
            Vehicle vehicle = new Vehicle("ABC123");
            ParkingSlot slot = new ParkingSlot("EC-001", ZoneType.economy, false, 8);

            // Definition of initial duration (5.0h) and initialPaid ($10.00)
            Ticket ticket = controller.issueTicket(vehicle, slot, 5.0);
            assertEquals(5.0, ticket.getInitialDurationHours(), DELTA);
            assertEquals(0.0, ticket.getExtendedDurationHours(), DELTA);
            assertEquals(10.00, ticket.getInitialPaid(), DELTA);

            // Use & Redefinition via extendTicket(+6.0h -> 11.0h total, $22.00 total, $12.00 extension)
            controller.extendTicket(ticket, 6.0);

            assertEquals(5.0, ticket.getInitialDurationHours(), DELTA);
            assertEquals(6.0, ticket.getExtendedDurationHours(), DELTA);
            assertEquals(11.0, ticket.getDurationHours(), DELTA);
            assertEquals(10.00, ticket.getInitialPaid(), DELTA);
            assertEquals(12.00, ticket.getExtensionPaid(), DELTA);
            assertEquals(22.00, ticket.getCalculatedFee(), DELTA);
        }

        // Traces def-use chain when extension guard rejects invalid input (< 0.5h):
        // Ensures original definitions on Ticket remain uncorrupted
        @Test
        @DisplayName("DU-Chain 2: Rejected extension preserves existing Ticket definitions")
        void testDataFlow_RejectedExtensionPreservesDefinitions() {
            Vehicle vehicle = new Vehicle("XYZ789");
            ParkingSlot slot = new ParkingSlot("UG-001", ZoneType.underground, false, 8);

            Ticket ticket = controller.issueTicket(vehicle, slot, 2.0);
            assertThrows(IllegalArgumentException.class, () -> controller.extendTicket(ticket, 0.25));

            assertEquals(2.0, ticket.getDurationHours(), DELTA);
            assertEquals(0.0, ticket.getExtendedDurationHours(), DELTA);
            assertEquals(10.00, ticket.getCalculatedFee(), DELTA);
            assertEquals(0.0, ticket.getExtensionPaid(), DELTA);
        }
    }

    // =========================================================================
    // 3. INTEGRATION TESTING (Controller + Model + View Interaction)
    // =========================================================================
    @Nested
    @DisplayName("3. Integration Testing")
    class IntegrationTesting {

        @Test
        @DisplayName("Integration 1: Initial ticket issuance updates Slot, Ticket, and TerminalView receipt")
        void testIntegration_InitialIssuanceAndReceiptOutput() {
            Vehicle vehicle = new Vehicle("uor375");
            ParkingSlot slot = new ParkingSlot("ST-001", ZoneType.surface, false, 8);
            TerminalView view = new TerminalView();

            Ticket ticket = controller.issueTicket(vehicle, slot, 3.5);
            assertEquals(SlotState.occupied, slot.getState());

            String output = captureReceiptOutput(view, ticket);
            assertTrue(output.contains("UOR375"));
            assertTrue(output.contains("Standard"));
            assertTrue(output.contains("Duration      : Parking valid for 3.5 hours"));
            assertTrue(output.contains("Total Fee     : $10.50"));
            assertFalse(output.contains("Extension Paid"));
        }

        @Test
        @DisplayName("Integration 2: Extended ticket updates Controller, Ticket, and TerminalView breakdown")
        void testIntegration_ExtendedTicketAndReceiptOutput() {
            Vehicle vehicle = new Vehicle("ABC789");
            ParkingSlot slot = new ParkingSlot("PL-001", ZoneType.plugin, true, 8);
            TerminalView view = new TerminalView();

            Ticket ticket = controller.issueTicket(vehicle, slot, 2.0);
            controller.extendTicket(ticket, 1.5);

            String output = captureReceiptOutput(view, ticket);
            assertTrue(output.contains("ABC789"));
            assertTrue(output.contains("Plug-in"));
            assertTrue(output.contains("Initial Time  : 2 hours"));
            assertTrue(output.contains("Extended Time : 1.5 hours"));
            assertTrue(output.contains("Duration      : Parking valid for 3.5 hours"));
            assertTrue(output.contains("Initial Paid  : $8.00"));
            assertTrue(output.contains("Extension Paid: $6.00"));
            assertTrue(output.contains("Total Fee     : $14.00"));
        }

        private String captureReceiptOutput(TerminalView view, Ticket ticket) {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            PrintStream originalOut = System.out;
            System.setOut(new PrintStream(buffer));
            try {
                view.displayReceipt(ticket);
            } finally {
                System.setOut(originalOut);
            }
            return buffer.toString();
        }
    }

    // =========================================================================
    // 4. BOUNDARY VALUE TESTING (BVA - Black-Box)
    // =========================================================================
    @Nested
    @DisplayName("4. Boundary Value Testing (Black-Box)")
    class BoundaryValueTesting {

        static Stream<Arguments> pricingBoundaries() {
            return Stream.of(
                Arguments.of("Standard / min 0.5h", ZoneType.surface, false, 0.5, 1.50),
                Arguments.of("Standard / nominal 1.0h", ZoneType.surface, false, 1.0, 3.00),
                Arguments.of("Standard / max 8.0h", ZoneType.surface, false, 8.0, 24.00),
                Arguments.of("Economy / min 0.5h", ZoneType.economy, false, 0.5, 1.00),
                Arguments.of("Economy / nominal 1.0h", ZoneType.economy, false, 1.0, 2.00),
                Arguments.of("Economy / max 8.0h", ZoneType.economy, false, 8.0, 16.00),
                Arguments.of("Plug-in / min 0.5h", ZoneType.plugin, true, 0.5, 2.00),
                Arguments.of("Plug-in / nominal 1.0h", ZoneType.plugin, true, 1.0, 4.00),
                Arguments.of("Plug-in / max 8.0h", ZoneType.plugin, true, 8.0, 32.00),
                Arguments.of("Underground / min 0.5h", ZoneType.underground, false, 0.5, 2.50),
                Arguments.of("Underground / nominal 1.0h", ZoneType.underground, false, 1.0, 5.00),
                Arguments.of("Underground / max 8.0h", ZoneType.underground, false, 8.0, 40.00)
            );
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("pricingBoundaries")
        void testDurationAndRateBoundaries(
                String label, ZoneType zone, boolean usesPlug, double hours, double expectedFee) {
            assertEquals(expectedFee, controller.calculateFee(zone, hours, usesPlug), DELTA);
        }

        @Test
        @DisplayName("BVA Duration: Just below min (0.49h) and just above max (8.01h) rejected")
        void testOutOfBoundsDurationsRejected() {
            ParkingSlot slot1 = new ParkingSlot("ST-01", ZoneType.surface, false, 8);
            ParkingSlot slot2 = new ParkingSlot("PL-01", ZoneType.plugin, true, 8);

            assertThrows(IllegalArgumentException.class,
                    () -> controller.issueTicket(new Vehicle("ABC123"), slot1, 0.49));
            assertThrows(IllegalArgumentException.class,
                    () -> controller.issueTicket(new Vehicle("ABC123"), slot2, 8.01));
        }

        @Test
        @DisplayName("BVA License Plate Length: 2 (invalid), 3 (min valid), 7 (max valid), 8 (invalid)")
        void testLicensePlateLengthBoundaries() {
            assertFalse(Vehicle.isValidPlate("A1"));
            assertTrue(Vehicle.isValidPlate("A1B"));
            assertTrue(Vehicle.isValidPlate("ABC1234"));
            assertFalse(Vehicle.isValidPlate("ABC12345"));
        }
    }

    // =========================================================================
    // 5. EQUIVALENCE CLASS TESTING (ECT - Black-Box)
    // =========================================================================
    @Nested
    @DisplayName("5. Equivalence Class Testing (Black-Box)")
    class EquivalenceClassTesting {

        // Partition EC1 (Valid Plates): 3-7 alphanumeric chars, lowercase & uppercase normalized
        @Test
        @DisplayName("ECT Plate Valid Partition: Alphanumeric strings normalized to uppercase")
        void testValidPlateEquivalenceClass() {
            Vehicle v1 = new Vehicle("abc123");
            Vehicle v2 = new Vehicle("sk99");
            assertEquals("ABC123", v1.getLicensePlate());
            assertEquals("SK99", v2.getLicensePlate());
        }

        // Partition EC2 (Invalid Plates): Null, empty, special symbols, wrong lengths
        @Test
        @DisplayName("ECT Plate Invalid Partition: Null, blank, or non-alphanumeric throws exception")
        void testInvalidPlateEquivalenceClass() {
            assertThrows(IllegalArgumentException.class, () -> new Vehicle(null));
            assertThrows(IllegalArgumentException.class, () -> new Vehicle("   "));
            assertThrows(IllegalArgumentException.class, () -> new Vehicle("AB-123"));
            assertThrows(IllegalArgumentException.class, () -> new Vehicle("AB@12"));
        }

        // Partition EC3 (Valid vs Invalid Durations): <= 0, (0, 0.5), [0.5, 8.0], > 8.0
        @Test
        @DisplayName("ECT Duration Partitions: Negative, Zero, Valid [0.5-8.0], and Over-Cap (>8.0)")
        void testDurationEquivalencePartitions() {
            ParkingSlot slot = new ParkingSlot("EC-01", ZoneType.economy, false, 8);

            // Invalid negative partition
            assertThrows(IllegalArgumentException.class,
                    () -> controller.issueTicket(new Vehicle("ABC123"), slot, -3.0));
            // Invalid zero partition
            assertThrows(IllegalArgumentException.class,
                    () -> controller.issueTicket(new Vehicle("ABC123"), slot, 0.0));
            // Invalid over-cap partition
            assertThrows(IllegalArgumentException.class,
                    () -> controller.issueTicket(new Vehicle("ABC123"), slot, 10.0));

            // Valid partition (4.5 hours -> $9.00)
            Ticket ticket = controller.issueTicket(new Vehicle("ABC123"), slot, 4.5);
            assertEquals(9.00, ticket.getCalculatedFee(), DELTA);
        }
    }

    // =========================================================================
    // 6. DECISION TABLE TESTING (Black-Box Rule Matrix)
    // Conditions: C1=Zone, C2=Slot State, C3=Duration Range
    // =========================================================================
    @Nested
    @DisplayName("6. Decision Table Testing (Black-Box)")
    class DecisionTableTesting {

        @ParameterizedTest(name = "Rule {0}: Zone={1}, State={2}, Duration={3}h -> ExpectedSuccess={4}")
        @CsvSource({
            "R1, surface, empty, 2.0, true",
            "R2, economy, empty, 0.5, true",
            "R3, plugin, empty, 8.0, true",
            "R4, underground, empty, 4.5, true",
            "R5, surface, occupied, 2.0, false",
            "R6, economy, empty, 0.0, false",
            "R7, plugin, empty, 8.5, false",
            "R8, underground, reserved, 3.0, false"
        })
        void testTicketIssuanceDecisionMatrix(
                String ruleId,
                ZoneType zone,
                SlotState initialState,
                double duration,
                boolean expectedSuccess) {

            Vehicle vehicle = new Vehicle("REG375");
            ParkingSlot slot = new ParkingSlot("DT-01", zone, zone == ZoneType.plugin, 8);
            slot.setState(initialState);

            if (expectedSuccess) {
                Ticket ticket = controller.issueTicket(vehicle, slot, duration);
                assertNotNull(ticket);
                assertEquals(SlotState.occupied, slot.getState());
                assertEquals(duration, ticket.getDurationHours(), DELTA);
            } else {
                assertThrows(RuntimeException.class, () -> {
                    controller.issueTicket(vehicle, slot, duration);
                });
            }
        }
    }

    // =========================================================================
    // 7. STATE TRANSITION TESTING (Black-Box Lifecycle States)
    // States: EMPTY -> OCCUPIED -> (EXTENDED / OCCUPIED) -> EMPTY
    // =========================================================================
    @Nested
    @DisplayName("7. State Transition Testing (Black-Box)")
    class StateTransitionTesting {

        @Test
        @DisplayName("State Lifecycle: EMPTY -> OCCUPIED -> Rejected Double-Book -> Extended -> EMPTY")
        void testParkingSlotStateTransitions() {
            ParkingSlot slot = new ParkingSlot("ST-01", ZoneType.surface, false, 8);
            Vehicle driver = new Vehicle("SK2026");

            // Initial State: EMPTY
            assertEquals(SlotState.empty, slot.getState());

            // Event 1: issueTicket -> Transitions to OCCUPIED
            Ticket ticket = controller.issueTicket(driver, slot, 2.0);
            assertEquals(SlotState.occupied, slot.getState());

            // Event 2: issueTicket on OCCUPIED slot -> Throws IllegalStateException, stays OCCUPIED
            assertThrows(IllegalStateException.class,
                    () -> controller.issueTicket(new Vehicle("OTH999"), slot, 1.0));
            assertEquals(SlotState.occupied, slot.getState());

            // Event 3: extendTicket on active ticket -> Remains OCCUPIED with updated duration
            controller.extendTicket(ticket, 3.0);
            assertEquals(SlotState.occupied, slot.getState());
            assertEquals(5.0, ticket.getDurationHours(), DELTA);

            // Event 4: releaseSlot -> Transitions back to EMPTY
            controller.releaseSlot(slot);
            assertEquals(SlotState.empty, slot.getState());
        }
    }

    // =========================================================================
    // 8. USE CASE TESTING (Black-Box End-to-End Scenarios)
    // =========================================================================
    @Nested
    @DisplayName("8. Use Case Testing (Black-Box)")
    class UseCaseTesting {

        @Test
        @DisplayName("UC-01 & UC-02: Driver parks in Underground lot (3.5h) and extends remotely (+6.5h)")
        void testUseCase1AndUseCase2_IssueAndCrossZoneExtension() {
            // UC-01: Driver enters plate and purchases 3.5h in Underground lot ($5.00/hr = $17.50)
            Vehicle driver = new Vehicle("UOR375");
            ParkingSlot ugSlot = new ParkingSlot("UG-001", ZoneType.underground, false, 8);
            Ticket ticket = controller.issueTicket(driver, ugSlot, 3.5);

            assertEquals("UOR375", ticket.getVehicle().getLicensePlate());
            assertEquals(3.5, ticket.getDurationHours(), DELTA);
            assertEquals(17.50, ticket.getInitialPaid(), DELTA);
            assertEquals(17.50, ticket.getCalculatedFee(), DELTA);

            // UC-02: Driver extends parking by 6.5h from any campus terminal (Total 10.0h = $50.00)
            controller.extendTicket(ticket, 6.5);

            assertEquals(3.5, ticket.getInitialDurationHours(), DELTA);
            assertEquals(6.5, ticket.getExtendedDurationHours(), DELTA);
            assertEquals(10.0, ticket.getDurationHours(), DELTA);
            assertEquals(17.50, ticket.getInitialPaid(), DELTA);
            assertEquals(32.50, ticket.getExtensionPaid(), DELTA);
            assertEquals(50.00, ticket.getCalculatedFee(), DELTA);
        }

        @Test
        @DisplayName("UC-03: Driver checks lot rates and switches to Economy lot for budget stay")
        void testUseCase3_EconomyBudgetParkingSession() {
            Vehicle studentCar = new Vehicle("REG101");
            ParkingSlot ecoSlot = new ParkingSlot("EC-001", ZoneType.economy, false, 8);

            Ticket ticket = controller.issueTicket(studentCar, ecoSlot, 6.0);
            assertEquals(12.00, ticket.getCalculatedFee(), DELTA);
            assertEquals(SlotState.occupied, ecoSlot.getState());

            controller.releaseSlot(ecoSlot);
            assertEquals(SlotState.empty, ecoSlot.getState());
        }
    }
}