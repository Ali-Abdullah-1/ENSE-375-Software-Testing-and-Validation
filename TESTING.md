# Testing — Smart Parking Billing System (SPBS)

## 1. Introduction & Project Context
The Universal Smart Parking Billing System (SPBS) helps drivers find and pay for parking across campus lots while allowing flexible session extensions and clear billing receipts. Because drivers rely on accurate hourly pricing, valid time limits, and reliable slot availability, testing focuses on making sure core parking behaviors work predictably across normal and edge conditions. All test cases are organized in `SmartParkingBillingSystem/test/ParkingTests.java` and executed using JUnit 5.

## 2. Scope & Key Rules Verified
Testing covers the main billing and parking workflows across zone rates ($3/hr Standard, $2/hr Economy, $4/hr Plug-in, $5/hr Underground), plug usage rules, duration rules (0.5h minimum, 8.0h initial maximum, and extensions), slot status changes, and receipt details.

## 3. Test Categories, Paths & Flows

### Path Testing
Checks distinct execution paths through parking fee and duration validation so every branch is tested:
* **Path 1 (Below minimum duration):** Duration under 0.5h is rejected.
* **Path 2 (Valid duration, no plug surcharge):** Valid duration in a zone without an extra plug surcharge calculates base zone rate $\times$ hours.
* **Path 3 (Plug-in zone with plug enabled):** Plug-in zone uses its $4/hr rate without charging a duplicate plug surcharge.
* **Path 4 (Non-plug-in zone with plug enabled):** Non-plug-in zone with a plug adds the $1/hr plug surcharge.

### Data Flow Testing
Follows how parking values are created, updated, and kept safe during normal use and invalid input:
* **Flow 1 (Initial ticket $\rightarrow$ extension):** Initial duration and initial payment are recorded when parking starts, then updated with added hours, extension cost, and new total duration/fee when extended.
* **Flow 2 (Invalid extension attempt):** An invalid extension (under 0.5h) is rejected while keeping the original duration, fee, and payment values unchanged.

### Integration Testing
Checks that multiple parts of the system work together during a parking session:
* **Flow 1 (Initial parking):** Starting a session marks the slot as occupied, records ticket details, and shows the initial time and total fee on the receipt.
* **Flow 2 (Extended parking):** Extending a session updates the time and fee totals and shows initial time, extended time, total duration, initial paid, extension paid, and total fee on the receipt.

### Boundary Value Testing
Checks exact limits and values right outside allowed ranges:
* **Durations:** `0.49h` (rejected), `0.5h` (minimum valid), `1.0h` (standard sample), `8.0h` (maximum initial valid), and `8.01h` (rejected).
* **License plate lengths:** `2` characters (invalid), `3` characters (minimum valid), `7` characters (maximum valid), and `8` characters (invalid).

### Equivalence Class Testing
Tests representative inputs from each valid and invalid group so each case has a clear purpose:
* **License Plates — Valid Class:** 3–7 alphanumeric characters (normalized to uppercase).
* **License Plates — Invalid Classes:** `null`, blank/spaces only, punctuation/symbols, or lengths outside 3–7 characters.
* **Durations — Valid Class:** `0.5h` to `8.0h` for initial parking.
* **Durations — Invalid Classes:** Negative numbers, `0.0h`, values between `0.0h` and `0.5h`, and initial durations over `8.0h`.

### Decision Table Testing
Checks combinations of **Zone Type**, **Slot State** (empty, occupied, reserved), and **Duration** against expected results:
* **Valid combinations:** Empty slot + valid zone + valid duration $\rightarrow$ ticket created and slot becomes occupied.
* **Invalid combinations:** Occupied or reserved slot, zero duration, or over-limit initial duration $\rightarrow$ action rejected.

### State Transition Testing
Follows how a parking slot changes state over time:
* **Empty $\rightarrow$ Occupied** when a ticket is issued.
* **Remains Occupied** if someone tries to extend an active ticket or if someone tries to park in an already occupied lot because more than one vehicle can use the same parking lot (It is not limited to number of slots).
* **Occupied $\rightarrow$ Empty** when the slot is released.

### Use Case Testing
Tests full user scenarios from start to finish:
* **Use Case 1 (Park & issue ticket):** A driver provides a plate, picks a lot, and gets a ticket for a valid duration.
* **Use Case 2 (Extend parking):** A driver adds more time to an active ticket and gets updated duration and fee totals.
* **Use Case 3 (Budget parking & release):** A driver uses a lower-cost lot and releases the slot when done.

## 4. Conclusion
Combining white-box checks (paths and data flow) with black-box and end-to-end tests (boundaries, equivalence classes, decision rules, state transitions, and use cases) gives clear confidence in SPBS's core billing and slot-handling behavior. Keeping the test suite structured and readable also makes it straightforward to re-run and expand as the system evolves.
