# University of Regina - ENSE 375 - Software Testing and Validation
## Smart Parking Billing System (SPBS)

**Team Members:**
- Ali Abdullah - 200518299
- Abraham Omoregie - 200507536
- Fairuz Nawar - 200515433
- Muhammad Shami - 200491628

---

## Table of Contents
1. [Introduction](#1-introduction)
2. [Design Problem](#2-design-problem)
  - [2.1 Problem Definition](#21-problem-definition)
  - [2.2 Design Requirements](#22-design-requirements)
    - [2.2.1 Functions](#221-functions)
    - [2.2.2 Objectives](#222-objectives)
    - [2.2.3 Constraints](#223-constraints)
3. [Solution](#3-solution)
  - [3.1 Solution 1](#31-solution-1)
  - [3.2 Solution 2](#32-solution-2)
  - [3.3 Final Solution](#33-final-solution)
    - [3.3.1 Components](#331-components)
    - [3.3.2 Environmental, Societal, Safety, and Economic Considerations](#332-environmental-societal-safety-and-economic-considerations)
    - [3.3.3 Test Cases and Results](#333-test-cases-and-results)
    - [3.3.4 Limitations](#334-limitations)
4. [Team Work](#4-team-work)
  - [4.1 Meeting 1](#41-meeting-1)
  - [4.2 Meeting 2](#42-meeting-2)
  - [4.3 Meeting 3](#43-meeting-3)
5. [Project Management](#5-project-management)
6. [Conclusion and Future Work](#6-conclusion-and-future-work)
7. [References](#7-references)
8. [Appendix](#8-appendix)

---

## 1. Introduction
This report documents the design, architecture, and comprehensive testing suites for the Smart Parking Billing System (SPBS). Campus parking system utilizes various distinct parking zones, including underground parkades, standard surface lots, economy outer lots, and block-heater electrical plug equipped lots, that are tied to specific time duration as well. Current physical terminal meters are location-bound which creates an inconvenience for people as they are forced to walk back to the specific lot to extend parking time.

The SPBS project addresses this issue by providing a centralized Java terminal application using Model-View-Controller (MVC) architecture. The focus of this project is to apply software testing methodologies including path testing, data flow testing, integration testing, boundary value testing, equivalence class testing, decision tables testing, state transition testing, and use case testing, using JUnit test suites to ensure reliability.

---

## 2. Design Problem

### 2.1 Problem Definition
Campus parking management utilizes various distinct parking zones, including underground parkades, standard surface lots, economy outer lots, and block-heater electrical plug equipped lots. Currently, physical terminal meters are location-bound. People who do not use a mobile app and need to extend their parking duration have to physically walk back to the specific terminal meter tied to their parking lot to pay, causing significant inconvenience - especially during harsh weathers or while attending class.

This project focuses on building a Java terminal application using Model-View-Controller (MVC) architecture to allow cross-zone billing and systematically validate its core business logic using comprehensive JUnit test suites.

### 2.2 Design Requirements

#### 2.2.1 Functions
- **Calculate** parking fees dynamically based on duration, parking zone tier, and plug-in power usage.
- **Validate** license plate format and input parameters before issuing or extending a ticket.
- **Update** parking slot states (`empty`, `occupied`, `reserved`) across ticket issuance, extension, and release in the current implementation (`PAYMENT_PENDING` and `EXPIRED` were considered in early planning).
- **Process** cross-zone ticket extensions from any terminal location without altering the original spot assignment.
- **Generate** payment receipts and audit log records for administrative reporting.

#### 2.2.2 Objectives
- **Accurate:** Ensure zero calculation errors across all tiered fee calculations and peak-hour multipliers.
- **Reliable:** Prevent system crashes or invalid state overrides during spot updates.
- **Efficient:** Minimize processing steps so terminal ticket issuance completes instantly.
- **Maintainable:** Structure source code cleanly using MVC separation to simplify unit testing in JUnit.
- **User-Friendly:** Provide clear command-line prompts and error messages for driver interaction.

#### 2.2.3 Constraints
- **Constraint 1 (Language & Framework):** The application must be implemented in Java and tested using JUnit.
- **Constraint 2 (Architecture):** Code management must strictly follow the Model-View-Controller (MVC) pattern.
- **Constraint 3 (Reliability / Access Control):** The system enforces a `0.5h` minimum duration and `8.0h` initial ticket limit in the current implementation, while extensions may exceed `8.0h` (an earlier draft constraint noted a 4-hour underground cap).
- **Constraint 4 (Economic / Security):** Unpaid transactions must revert spot status to `EMPTY` or `EXPIRED` within a timeout threshold without applying charges.
- **Constraint 5 (Sustainability):** The system must track electrical plug usage separately for block-heater stalls to regulate winter energy consumption metrics.

---

## 3. Solution
In accordance with the iterative engineering design process, multiple software architectural concepts were evaluated to implement the Smart Parking Billing System (SPBS). Each iteration was assessed based on its ability to satisfy system functions, adhere to binary constraints, and support comprehensive automated unit testing using JUnit.

### 3.1 Solution 1 - Inflexible Single-Zone Console Application (Base Draft)
The initial design concept proposed a uniform (inflexible) Java application where user input, pricing logic, and spot tracking were combined within a single class using static methods. This solution focused exclusively on standard surface lot billing without distinguishing between parking zones or electrical plug usage.

- **Design Description:** A single `Main` class handled terminal prompts, hard-coded fee calculations ($3.00/hour), and basic console output.
- **Testing Evaluation & Rejection:** From a software testing perspective, this design was rejected due to high code coupling (testing perspective) because the price calculation code was directly mixed with different screen prompts. As a result, automated JUnit tests could not test the pricing rules in isolation without getting stuck waiting for a human to type inputs on the keyboard. Furthermore, it failed to support cross-zone extensions or variable pricing tiers.

### 3.2 Solution 2 - Flexible Multi-Class Architecture (Updated Draft but Pre-MVC)
The second iteration improved upon Solution 1 by separating the project into distinct Java classes (`ParkingLot`, `Vehicle`, `Ticket`) and introducing basic multi-zone pricing logic (Underground, Surface, Economy, and Plug-in stalls).

- **Design Description:** Business logic was refactored out of the main loop into helper classes, allowing basic calculations to be invoked programmatically. Cross-zone terminal selection was introduced, allowing drivers to specify their parking zone.
- **Testing Evaluation & Rejection:** While an improvement, this architecture still lacked a formal Model-View-Controller (MVC) separation. The `ParkingLot` class maintained both data state and user view updates, leading to side effects during state transition tests. Additionally, error handling relied on direct console outputs rather than throwing testable custom exceptions, making automated edge-case verification (such as boundary value time extensions or invalid plate formats) inefficient and brittle. Consequently, a third iteration was required to achieve full testability.

### 3.3 Final Solution
The final solution implements the Smart Parking Billing System (SPBS) using a Model-View-Controller (MVC) structure in Java, separating domain models, billing and session control logic, and terminal receipt rendering so core behaviors can be tested with JUnit 5.

#### 3.3.1 Components
- **Model (`model.Vehicle`, `model.ParkingSlot`, `model.Ticket`):**
  - `Vehicle` normalizes and validates license plates (3–7 alphanumeric characters, uppercased).
  - `ParkingSlot` tracks zone type (`surface`, `economy`, `plugin`, `underground`) and slot state (`empty`, `occupied`, `reserved`).
  - `Ticket` tracks initial duration and initial payment, extension duration and extension payment, and total calculated fee.
- **Controller (`controller.ParkingController`):**
  - Calculates fees across zones and plug usage, issues tickets, extends tickets, and releases slots.
- **View (`view.TerminalView`):**
  - Formats and displays terminal receipts for initial and extended tickets.
- **Test Suite (`test/ParkingTests.java`):**
  - Uses JUnit 5 `@Nested` classes covering Path Testing, Data Flow Testing, Integration Testing, Boundary Value Testing, Equivalence Class Testing, Decision Table Testing, State Transition Testing, and Use Case Testing.

#### 3.3.2 Environmental, Societal, Safety, and Economic Considerations
- **Environmental:** Tracking plug-in usage and zone pricing supports awareness of electrical power consumption during cold weather and encourages efficient lot selection.
- **Societal:** Allowing drivers to extend parking sessions across zones reduces unnecessary trips back to a specific lot meter, especially during cold weather or busy class schedules.
- **Safety:** Reducing extra walks across parking areas in poor weather or low light lowers exposure to slips, trips, and vehicle movement.
- **Economic:** Clear hourly rates ($3/hr Standard, $2/hr Economy, $4/hr Plug-in, $5/hr Underground) and itemized receipts provide predictable costs for drivers.

#### 3.3.3 Test Cases and Results
All eight test categories in `test/ParkingTests.java` were run with JUnit 5 and passed:
- **Path Testing:** Checked minimum duration rejection (`< 0.5h`), valid pricing without extra plug surcharge, plug-in zone pricing without duplicate surcharge, and non-plug-in zones with a `+$1.00/hr` plug surcharge.
- **Data Flow Testing:** Checked definition-use flow for initial duration/payment, extension duration/payment, and total fee across valid extensions and rejected short extensions (`0.25h`).
- **Integration Testing:** Checked interaction across `Vehicle`, `ParkingSlot`, `ParkingController`, `Ticket`, and `TerminalView` for initial and extended ticket receipts.
- **Boundary Value Testing:** Checked duration boundaries (`0.49h`, `0.5h`, `1.0h`, `8.0h`, `8.01h`) and license plate length boundaries (`2`, `3`, `7`, `8` characters).
- **Equivalence Class Testing:** Checked valid and invalid classes for license plates (case normalization, null/blank, punctuation, invalid lengths) and durations (negative, zero, valid `[0.5h, 8.0h]`, and over-cap).
- **Decision Table Testing:** Checked rule combinations (`R1`–`R8`) across zone type, slot state, and duration for valid ticket issuance and rejected invalid cases.
- **State Transition Testing:** Checked slot transitions (`empty` $\rightarrow$ `occupied` on ticket issuance, remaining `occupied` on rejected duplicate booking or extension, and returning to `empty` on slot release).
- **Use Case Testing:** Checked end-to-end flows including Underground parking with extension and Economy parking with slot release.

#### 3.3.4 Limitations
- **Terminal Interface Only:** Runs as a command-line terminal application rather than a mobile app or graphical interface.
- **In-Memory Data:** Tickets and slot states stay in memory during execution without persistent database storage.
- **Extension Duration Behavior:** Extensions can move total duration past `8.0h` once an initial valid ticket (`0.5h`–`8.0h`) is issued.

---

## 4. Team Work
Throughout the project, the team coordinated via phone messages and held bi-weekly in-class discussions alongside focused library work sessions to align on progress and resolve issues.

### 4.1 Meeting 1
**Location:** Library

| Date | Time | Topics Discussed & Outcomes | Completion State | Action Items |
| :--- | :--- | :--- | :--- | :--- |
| Oct 07, 2026 (Wednesday) | 1:00 PM – 2:30 PM | Reviewed the final design project scope, planned flow graphs, and decided how the terminal-based machine interface should be structured. | **Documentation:** 20%<br>**Implementation:** 0%<br>**Testing:** 0% | Draft initial project notes, flow graphs, and terminal interface layout. |

### 4.2 Meeting 2
**Location:** Library

| Date | Time | Topics Discussed & Outcomes | Completion State | Action Items |
| :--- | :--- | :--- | :--- | :--- |
| Oct 21, 2026 (Wednesday) | 1:00 PM – 3:00 PM | Focused on the fourth main deliverable and divided core responsibilities: Ali took lead on documentation, project oversight, and quality refinement; Abraham took lead on code implementation; and Fairuz and Sami took lead on testing. Following this session, the team stepped up collaboration noticeably during classes and over phone messages. | **Documentation:** 30%<br>**Implementation:** 20%<br>**Testing:** 10% | Advance MVC code implementation, expand test coverage, and refine documentation. |

### 4.3 Meeting 3
**Location:** Library

| Date | Time | Topics Discussed & Outcomes | Completion State | Action Items |
| :--- | :--- | :--- | :--- | :--- |
| Dec 01, 2026 (Wednesday) | 1:00 PM – 2:30 PM | Assessed the project at roughly 90% completion and worked together to help members troubleshoot individual roadblocks, with continued project oversight, cleanup, and polishing across deliverables. | **Documentation:** 60%<br>**Implementation:** 90%<br>**Testing:** 90% | Resolve remaining individual blockers, polish deliverables, and finalize repository submission. |

After the third meeting, the team continued collaborating over phone messages to get to 100% of each task.

---

## 5. Project Management
- **Communication & Meetings:** The team coordinated via phone messages and had in-class meetings bi-weekly to talk about stuff, supplemented by library sessions.
- **Version Control & Testing:** Code, JUnit 5 tests, and project documentation were maintained in Git/GitHub and executed in VS Code.
- **Workflow & Syncing:** Work progressed across MVC implementation, JUnit 5 test authoring, `TESTING.md`, and `REPORT.md`, resolving workspace and `git pull` / `git push` sync steps along the way.

---

## 6. Conclusion and Future Work
The Smart Parking Billing System (SPBS) meets its goal of modeling multi-zone parking billing, ticket extensions, and receipt output using an MVC layout backed by a passing JUnit 5 test suite across all eight required testing techniques.

**Future Work:**
- Add persistent storage so active tickets and records remain available after restarting the program.
- Add a graphical or mobile interface and automated test runs on repository pushes.

---

## 7. References
No external references are cited in this report.

---

## 8. Appendix
- **JUnit 5 Test Suite:** `SmartParkingBillingSystem/test/ParkingTests.java`
- **Testing Document:** `TESTING.md`
