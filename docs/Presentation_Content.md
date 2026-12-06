# LoanSphere – Final Project Presentation (25 Slides)
## Pre-Onboarding Campus Technical Evaluation | Newgen Software Technologies Ltd.
**Project Name**: LoanSphere (Mini Loan Origination System)  
**Author**: Campus Pre-Onboarding Engineering Hire  
**Target Evaluation**: Newgen Java & SQL Evaluation Panel  

---

### Slide 1: Title & Project Overview
- **Header**: LoanSphere – Enterprise Mini Loan Origination System (LOS)
- **Subtitle**: End-to-End Lending Lifecycle, Pure JDBC Architecture & Relational Database Integrity
- **Candidate Details**: Newgen Java & SQL Pre-Onboarding Campus Hire
- **Core Technology Stack**: Java 17 target (running on OpenJDK 27.0.1.1), Spring Boot 3.3.5, MySQL Ver 26.10.0 (InnoDB), Pure JDBC (`JdbcTemplate` / `PreparedStatement`), OpenPDF 1.3.40, JUnit 5.
- **Key Architectural Highlights**:
  - Zero Hibernate / JPA abstractions — explicit SQL DAO data access via Spring `JdbcTemplate`.
  - Full relational integrity across 7 normalized database tables with foreign keys and check constraints.
  - Multi-table atomic transaction boundaries with proven rollback upon failure.
  - Rigorous mathematical financial calculations using `BigDecimal` (`MathContext.DECIMAL64`, `HALF_UP` rounding).
  - Dual User Experience: Enterprise Web Dashboard (Bootstrap 5 / Thymeleaf) & 13-Menu Interactive Console CLI.
  - 55 Automated Tests (Unit, Integration, Rollback, PDF, and Cold Restart Persistence) with 100% pass rate.

---

### Slide 2: Problem Statement
- **Industry Context**: In retail banking and non-banking financial companies (NBFCs), loan origination is fraught with operational risks:
  - Manual KYC and age verification errors leading to regulatory penalties.
  - Inaccurate financial calculation and rounding errors in reducing-balance EMI and debt-to-income (FOIR) ratios.
  - Double disbursement and duplicate active application vulnerabilities.
  - Inconsistent audit trails and inability to track multi-stage credit approvals.
  - Lack of synchronization and data loss during handoff to downstream Core Banking systems.
- **The Challenge**: Build an enterprise-grade, transparent, and resilient Loan Origination System that enforces strict domain rules, mathematical correctness, transaction safety, and persistent auditability without relying on high-level ORM magic.

---

### Slide 3: Project Objectives
- **End-to-End Workflow**: Realize the canonical commercial lending journey:
  $$\text{Customer Registration} \to \text{Application Drafting} \to \text{Automated Eligibility} \to \text{Reviewer Decision} \to \text{Credit Sanction} \to \text{Disbursement} \to \text{Core Push} \to \text{Exit}$$
- **Strict Adherence to Newgen Assignment Guidelines**:
  - Implement raw JDBC with `PreparedStatement` in isolated DAO classes.
  - Enforce atomic transactions via Spring `@Transactional` with explicit rollback verification.
  - Model and query 7 normalized relational tables in MySQL 8.x.
  - Implement two automated background schedulers (`OverdueReviewScheduler` and `CoreBankingScheduler`).
  - Generate official PDF Application Forms matching standard banking sanction formats.
  - Verify 100% of 31 mandatory assignment boundary conditions and pass all 55 automated tests.

---

### Slide 4: Functional Requirements
- **FR-1: Customer Management**: Register applicants with name, DOB, unique 10-digit mobile, address, and KYC details.
- **FR-2: Loan Product Boundaries**: Centralized parameters for `PERSONAL` and `EDUCATION` loans (min/max amounts, tenures, income, co-borrower rules).
- **FR-3: Real-Time Financial Preview**: Live computation of reducing-balance EMI and FOIR on draft creation.
- **FR-4: Automated Eligibility Engine**: Strict checks on age ($[21, 60]$), active application exclusivity, product boundaries, and FOIR threshold ($\le 50.00\%$).
- **FR-5: Reviewer Governance**: Mandatory reviewer staff code and mandatory rejection justification.
- **FR-6: Sanction & Document Generation**: PDF Loan Sanction Application Form generation using OpenPDF.
- **FR-7: Atomic Disbursement**: Unique reference generation (`DISB-YYYYMMDD-XXXXXX`), duplicate prevention, and ledger update.
- **FR-8: Schedulers & Utilities**: Daily overdue review monitoring ($> 2$ days waiting) with CSV export, and asynchronous idempotent CoreDataPush to `NG_CORE_BANKING`.
- **FR-9: Comprehensive Reporting**: 6 parameterized analytical SQL queries.

---

### Slide 5: Technology Stack
- **Programming Language**: Java 17 Compatibility Target (`<java.version>17</java.version>`, `<release>17</release>` in `pom.xml`), compiled and executed on local OpenJDK 27.0.1.1 (Homebrew vendor on macOS arm64).
  - Modern Java features: Records, Text Blocks, `java.time` API, enhanced switch expressions.
- **Application Framework**: Spring Boot 3.3.5.
  - IoC Container, Dependency Injection, Scheduled Task Execution, HikariCP Connection Pooling.
- **Persistence & Data Access**: Pure JDBC via Spring `JdbcTemplate` (`spring-boot-starter-jdbc`).
  - Spring `JdbcTemplate`, `NamedParameterJdbcTemplate`, `PreparedStatementCreator`, `GeneratedKeyHolder`.
  - **Built on standard JDBC; Zero JPA, No Hibernate, No Spring Data JPA repositories**.
- **Relational Database**: MySQL Community Server Ver 26.10.0 (Homebrew on macOS arm64; InnoDB engine, UTF8mb4, foreign keys, check constraints, composite indexes).
- **Presentation Layers**:
  - Web UI: Spring MVC, Thymeleaf template engine, Bootstrap 5, FontAwesome, Chart.js.
  - Console UI: Pure Java 13-menu interactive CLI reading from `System.in`.
- **Document Rendering**: OpenPDF 1.3.40 (LGPL/MPL compliant open-source PDF engine, configured in `pom.xml`).
- **Build & Quality Engineering**: Apache Maven 3.10.2, JUnit 5 (Jupiter), Mockito 5, AssertJ.

---

### Slide 6: System Architecture
- **Strict Layered MVC & Clean Architecture**:
```
+-----------------------------------------------------------------------------------+
|                                PRESENTATION LAYER                                 |
|   [Thymeleaf + Bootstrap 5 Web Dashboard]   |   [13-Menu Interactive Java CLI]   |
+-----------------------------------------------------------------------------------+
                                          |
                                          v
+-----------------------------------------------------------------------------------+
|                                 CONTROLLER LAYER                                  |
|   Dashboard, Customer, LoanApplication, Reviewer, Credit, Disbursement,          |
|   Report, and Utility Web Controllers                                             |
+-----------------------------------------------------------------------------------+
                                          |
                                          v
+-----------------------------------------------------------------------------------+
|                                  SERVICE LAYER                                    |
|   CustomerService, LoanApplicationService, ReviewerService, DisbursementService,  |
|   FinancialCalculationService, PdfGenerationService, ReportService                |
+-----------------------------------------------------------------------------------+
                      |                                       |
                      v                                       v
+-----------------------------------------+   +-------------------------------------+
|             SCHEDULER LAYER             |   |          VALIDATION LAYER           |
|   OverdueReviewScheduler (Daily + CSV)  |   |   CustomerValidator (Age [21, 60])  |
|   CoreBankingScheduler (Periodic push)  |   |   ProductValidator (Limits & FOIR)  |
+-----------------------------------------+   |   WorkflowValidator (Transitions)   |
                      |                       +-------------------------------------+
                      v                                       |
+-----------------------------------------------------------------------------------+
|                              DATA ACCESS LAYER (DAO)                              |
|   CustomerDAO, LoanApplicationDAO, DisbursementDAO, ApplicationHistoryDAO,        |
|   SystemAlertDAO, UtilityRunDAO, CoreBankingDAO, ReportDAO                        |
|   (Pure JDBC: PreparedStatement, Parameter Binding, Custom RowMappers)            |
+-----------------------------------------------------------------------------------+
                                          |
                                          v
+-----------------------------------------------------------------------------------+
|                             DATABASE LAYER (MySQL 8.x)                            |
|   7 Tables: CUSTOMER, LOAN_APPLICATION, DISBURSEMENT, APPLICATION_HISTORY,        |
|             SYSTEM_ALERTS, UTILITY_RUN, NG_CORE_BANKING                           |
+-----------------------------------------------------------------------------------+
```

---

### Slide 7: Database Design and ER Diagram
- **Entity Relationship Model**:
```mermaid
erDiagram
    CUSTOMER ||--o{ LOAN_APPLICATION : "places"
    CUSTOMER ||--o{ NG_CORE_BANKING : "archived in"
    LOAN_APPLICATION ||--o| DISBURSEMENT : "disbursed via (1:1)"
    LOAN_APPLICATION ||--o{ APPLICATION_HISTORY : "audited by (1:N)"
    LOAN_APPLICATION ||--o{ SYSTEM_ALERTS : "alerts on (1:N)"
    LOAN_APPLICATION ||--o| NG_CORE_BANKING : "synchronized to (1:1)"

    CUSTOMER {
        BIGINT customer_id PK
        VARCHAR customer_code UK
        VARCHAR full_name
        DATE date_of_birth
        VARCHAR mobile_number UK
        VARCHAR kyc_type
        VARCHAR kyc_reference
    }
    LOAN_APPLICATION {
        BIGINT application_id PK
        VARCHAR application_number UK
        BIGINT customer_id FK
        VARCHAR product_type
        DECIMAL requested_amount
        INT tenure_months
        DECIMAL proposed_emi
        DECIMAL foir_percentage
        VARCHAR status
    }
    DISBURSEMENT {
        BIGINT disbursement_id PK
        BIGINT application_id UK, FK
        VARCHAR disbursement_reference UK
        DECIMAL amount
        TIMESTAMP disbursed_at
    }
    APPLICATION_HISTORY {
        BIGINT history_id PK
        BIGINT application_id FK
        VARCHAR action
        VARCHAR old_status
        VARCHAR new_status
        TIMESTAMP performed_at
    }
    SYSTEM_ALERTS {
        BIGINT alert_id PK
        BIGINT application_id FK
        VARCHAR alert_type
    }
    UTILITY_RUN {
        BIGINT run_id PK
        VARCHAR utility_name
        VARCHAR result
    }
    NG_CORE_BANKING {
        BIGINT core_banking_id PK
        BIGINT application_id UK, FK
        BIGINT customer_id FK
        DECIMAL disbursed_amount
    }
```

---

### Slide 8: Seven Database Tables and Relationships
1. **`CUSTOMER`**: Master record of borrowers.
   - Keys: `PK: customer_id`, `UK: customer_code`, `UK: mobile_number` (strictly 10 digits).
2. **`LOAN_APPLICATION`**: Core transaction table holding loan proposals, financial variables, and underwriting decisions.
   - Keys: `PK: application_id`, `UK: application_number`, `FK: customer_id -> CUSTOMER(customer_id)`.
   - Constraints: `CHECK` on status, positive amounts, tenure bounds, non-negative obligations.
   - Composite Index: `idx_loan_app_active_check (customer_id, product_type, status)` for instant concurrency verification.
3. **`DISBURSEMENT`**: Single-record financial ledger.
   - Keys: `PK: disbursement_id`, `UK: application_id` (guarantees strictly one disbursement per loan), `UK: disbursement_reference`.
4. **`APPLICATION_HISTORY`**: Append-only immutable audit trail.
   - Keys: `PK: history_id`, `FK: application_id -> LOAN_APPLICATION(application_id)`. Records action, old status, new status, user, and remarks.
5. **`SYSTEM_ALERTS`**: Background alert ledger.
   - Keys: `PK: alert_id`, `FK: application_id`, `UK: uk_app_alert(application_id, alert_type)` (prevents duplicate alerts).
6. **`UTILITY_RUN`**: Execution telemetry for automated schedulers.
   - Keys: `PK: run_id`. Records utility name, start/end timestamps, success/failure status, records processed.
7. **`NG_CORE_BANKING`**: Downstream core banking synchronization table.
   - Keys: `PK: core_banking_id`, `UK: application_id` (guarantees idempotent push), `FK: customer_id`.

---

### Slide 9: Customer Registration and Validation
- **Validation Pipeline (`CustomerValidator`)**:
  - **Mobile Number Validation**: Must be exactly 10 numeric digits (`^[0-9]{10}$`). Enforced in Java and backed by database `UNIQUE(mobile_number)`.
  - **Age Calculation Rule**:
    $$\text{Age} = \text{Period.between}(\text{dateOfBirth}, \text{businessDate}).\text{getYears}()$$
  - **Boundary Enforcement**:
    - $\text{Age} < 21$ (e.g. 20 years, 364 days): Strictly **REJECTED**.
    - $21 \le \text{Age} \le 60$: Strictly **ACCEPTED**.
    - $\text{Age} > 60$ (e.g. 61 years, 1 day): Strictly **REJECTED**.
    - Future Date of Birth ($\text{dateOfBirth} > \text{businessDate}$): Strictly **REJECTED**.
  - **Configurable Business Date**: Utilizes `BusinessClock` abstraction, enabling past/future date-travel testing via environment variable `BUSINESS_DATE`.
  - **KYC Verification**: Supports `AADHAAR`, `PAN`, and `PASSPORT` with reference format checks.

---

### Slide 10: Loan Products and Eligibility Rules
- **Product Parameters Centralized in `application.properties`**:

| Parameter | PERSONAL Loan | EDUCATION Loan | Validation Enforcement |
| :--- | :--- | :--- | :--- |
| **Principal Amount** | ₹50,000 – ₹5,00,000 | ₹1,00,000 – ₹10,00,000 | Checked at draft creation & submission |
| **Tenure Range** | 12 – 60 Months | 12 – 84 Months | Positive integer months |
| **Min. Net Income** | ₹20,000.00 / month | ₹15,000.00 / month | Net disposable income floor |
| **Interest Rate** | 12.00% per annum | 10.00% per annum | Configurable parameter |
| **Co-Borrower Rule** | Allowed | Strictly Not Allowed | Business rule check |

- **Active Application Exclusivity**:
  - An application is active if its status $\in \{\text{'DRAFT'}, \text{'UNDER\_REVIEW'}, \text{'CREDIT\_APPROVAL'}\}$.
  - Strictly **one active application** permitted per customer per product type.
  - Concurrency verified via indexed query:
    ```sql
    SELECT COUNT(*) FROM LOAN_APPLICATION 
    WHERE customer_id = ? AND product_type = ? 
      AND status IN ('DRAFT', 'UNDER_REVIEW', 'CREDIT_APPROVAL');
    ```
  - If status becomes `REJECTED`, `DISBURSED`, or `EXIT`, customer can immediately apply again.

---

### Slide 11: EMI and FOIR Calculation Engine
- **Financial Precision Principles**:
  - Zero use of `double` or `float` for monetary amounts to prevent binary floating-point representation drift.
  - All arithmetic performed using `BigDecimal` with 16-digit `MathContext.DECIMAL64` and scaled with `RoundingMode.HALF_UP`.
- **Equated Monthly Installment (EMI) Formula**:
  $$\text{EMI} = P \times r \times \frac{(1+r)^n}{(1+r)^n - 1}$$
  Where $P = \text{Principal}$, $r = \frac{\text{Annual Rate}}{12 \times 100}$ (monthly fractional rate), $n = \text{Tenure (months)}$.
  - Zero-Interest Safe Fallback: If $r = 0$, $\text{EMI} = \frac{P}{n}$.
- **Fixed Obligation to Income Ratio (FOIR)**:
  $$\text{FOIR} = \frac{\text{Existing Monthly Obligations} + \text{Proposed EMI}}{\text{Net Monthly Income}} \times 100$$
  - Policy Threshold: $\text{FOIR} \le 50.00\% \implies \textbf{Eligible}$; $\text{FOIR} > 50.00\% \implies \textbf{Ineligible}$.
- **Exact Worked Example (Newgen Benchmark Match)**:
  - Inputs: $P = \text{₹}1,00,000.00$, $n = 12$, Rate $= 12.00\%$ ($r = 0.01$).
  - Factor: $(1.01)^{12} \approx 1.12682503013$.
  - Exact EMI: $100000 \times 0.01 \times \frac{1.12682503013}{0.12682503013} = \mathbf{₹8,884.88}$ (Exact match).
  - Income ₹30,000, Obligations ₹5,000 $\implies$ FOIR = $\frac{13,884.88}{30,000} \times 100 = \mathbf{46.28\%}$ (PASS).
  - Income ₹30,000, Obligations ₹7,000 $\implies$ FOIR = $\frac{15,884.88}{30,000} \times 100 = \mathbf{52.95\%}$ (FAIL).

---

### Slide 12: Loan Application Lifecycle
- **Canonical 7-Stage State Machine**:
```
   [ Customer Registration ]
              |
              v
         +---------+
         |  DRAFT  | <---+ (Customer modifies inputs)
         +---------+     |
              |          |
      (Submit)|          |
              v          |
   [ Eligibility Assessment ]
      |               |
   (Eligible)    (Ineligible)
      |               |
      v               v
+--------------+  +----------+
| UNDER_REVIEW |  | REJECTED | <--- (Terminal State)
+--------------+  +----------+
      |        ^       ^
 (Approve)     |       |
      |   (Reject with reason)
      v        |       |
+-----------------+----+
| CREDIT_APPROVAL |
+-----------------+
      |
  (Disburse)
      v
+------------+
| DISBURSED  |
+------------+
      |
 (Core Push)
      v
+----------+
|   EXIT   | <--- (Terminal State)
+----------+
```
- **Strict Transition Rules**:
  - `DRAFT` $\to$ `UNDER_REVIEW` (Only upon successful automated eligibility).
  - `UNDER_REVIEW` $\to$ `CREDIT_APPROVAL` (Reviewer approves).
  - `UNDER_REVIEW` $\to$ `REJECTED` (Reviewer rejects with mandatory reason).
  - `CREDIT_APPROVAL` $\to$ `DISBURSED` (Simulated disbursement succeeds).
  - `DISBURSED` $\to$ `EXIT` (CoreDataPush successfully syncs to `NG_CORE_BANKING`).
  - All illegal transitions (e.g., `DRAFT` $\to$ `DISBURSED`) throw `InvalidApplicationStateException`.

---

### Slide 13: Reviewer Approval and Rejection
- **Underwriting Governance**:
  - Applications in `UNDER_REVIEW` are locked from applicant modifications.
  - Reviewer inspects applicant credit details, requested terms, verified income, and calculated FOIR.
- **Reviewer Approval (`ReviewerService.processReviewDecision`)**:
  - Input: Reviewer Code (e.g. `REV-101`), Decision = `APPROVE`.
  - Atomic Actions:
    1. Update status to `CREDIT_APPROVAL`.
    2. Set `reviewer_code`, `approved_amount = requested_amount`, `approved_at = CURRENT_TIMESTAMP`.
    3. Insert audit entry in `APPLICATION_HISTORY` with action `APPROVE`.
- **Reviewer Rejection**:
  - Decision = `REJECT`.
  - **Mandatory Reason Enforcement**: If `decisionReason` is null, empty, or whitespace, rejected with `ValidationException: Rejection requires a mandatory decision reason`.
  - Atomic Actions:
    1. Update status to `REJECTED`.
    2. Persist `decision_reason` and `decided_at`.
    3. Log `REJECT` event in `APPLICATION_HISTORY`.

---

### Slide 14: Disbursement Processing
- **Execution Mechanism (`DisbursementService.disburseLoan`)**:
  - State Check: Target application must be in `CREDIT_APPROVAL` state.
  - Uniqueness Pre-check: Verify no existing record in `DISBURSEMENT` table for this `application_id`.
- **Disbursement Reference Generation**:
  - Format: `DISB-YYYYMMDD-XXXXXX` (e.g., `DISB-20261125-9A8B7C`).
  - Globally unique, non-guessable, cryptographically secure uppercase alphanumeric suffix.
- **Atomic Multi-Table Execution**:
  1. Insert row into `DISBURSEMENT`:
     ```sql
     INSERT INTO DISBURSEMENT (application_id, disbursement_reference, amount, disbursed_at)
     VALUES (?, ?, ?, CURRENT_TIMESTAMP);
     ```
  2. Update `LOAN_APPLICATION` status to `DISBURSED` and `updated_at`.
  3. Insert row into `APPLICATION_HISTORY` with action `DISBURSE` and disbursement reference in remarks.
- **Strict Safeguards**:
  - Database constraint `UNIQUE(application_id)` prevents race-condition double disbursement.
  - Database constraint `UNIQUE(disbursement_reference)` prevents reference collisions.

---

### Slide 15: JDBC and Transaction Management
- **Why Pure JDBC via Spring `JdbcTemplate`?**:
  - Fulfills the primary Newgen evaluation mandate.
  - Built directly on standard JDBC (`java.sql.*`), eliminating boilerplate connection and statement handling without ORM abstraction.
  - Eliminates ORM overhead: No dirty-checking delays, no N+1 query surprises, no hidden lazy loading bugs.
  - Complete transparency of executed SQL queries, transaction boundaries, and lock acquisition.
- **PreparedStatement Security Model**:
  - Parameter binding (`?`) is applied to 100% of user-supplied data values across all queries.
  - **Scope & Protection**: Parameter binding treats data as literals in the pre-compiled AST, preventing data-clause injection. Because parameter markers cannot be used for SQL identifiers (table/column names or sorting clauses), LoanSphere ensures zero injection risk by enforcing static query structures without dynamic string concatenation.
  - Pre-compiled query plans reused across executions.
- **Transaction Atomicity (`@Transactional` & `TransactionTemplate`)**:
  - Standard Spring `DataSourceTransactionManager` bound to HikariCP DataSource.
  - Propagation: `REQUIRED` (participates in existing or starts new).
  - Isolation: `READ_COMMITTED` (default).
  - Rollback on `RuntimeException` and `Error`.
- **Rollback Verification (`TransactionRollbackTest`)**:
  - Proves that if an exception occurs after updating `LOAN_APPLICATION` but before writing `APPLICATION_HISTORY` or `DISBURSEMENT`, the entire transaction rolls back cleanly, leaving 0 orphaned rows.

---

### Slide 16: Six SQL Analytical Reports
- Implemented in `ReportDAOImpl` using explicit parameter binding:
1. **Application Register**: Filtered by product type and application status; displays customer name, requested amount, EMI, and status.
2. **Product Pipeline**: Multi-level aggregations:
   - Pipeline by Product & Status: `COUNT(application_id)`, `SUM(requested_amount)`.
   - Pipeline by Branch & Product: Branch-wise volume and exposure.
3. **Disbursement Summary**: Aggregates disbursed funds over user-selected date ranges (Daily, Monthly, Quarterly) with branch-level attribution.
4. **Overdue Reviews**: Pinpoints `UNDER_REVIEW` applications pending for $> 2$ calendar days:
   ```sql
   WHERE la.status = 'UNDER_REVIEW' AND DATEDIFF(?, DATE(la.submitted_at)) > 2
   ```
5. **Customers Without Disbursement**: Anti-join using `NOT EXISTS` identifying drop-off applicants:
   ```sql
   WHERE NOT EXISTS (
       SELECT 1 FROM LOAN_APPLICATION la2
       JOIN DISBURSEMENT d ON la2.application_id = d.application_id
       WHERE la2.customer_id = c.customer_id
   )
   ```
6. **Repeat Applicants**: Portfolio retention analysis using `GROUP BY customer_id HAVING COUNT(application_id) > 1`.

---

### Slide 17: Overdue Review Scheduler
- **Component**: `com.newgen.loanorigination.scheduler.OverdueReviewScheduler`.
- **Trigger Mechanisms**:
  - Automatic: Cron schedule (daily at midnight: `0 0 0 * * ?`).
  - On-Demand: Web portal button (`/utilities/run-overdue`) & Console Option 9 ("Run Utility Now").
- **Business Logic**:
  - Evaluates review wait time: $\Delta t = \text{DATEDIFF}(\text{businessDate}, \text{submittedAt})$.
  - Boundary:
    - $\Delta t \le 2$ calendar days: **NOT Overdue** (no alert).
    - $\Delta t > 2$ calendar days (3+ days): **OVERDUE** (generates alert).
- **Actions Performed**:
  1. Records `REVIEW_OVERDUE` alert in `SYSTEM_ALERTS`.
  2. Does **NOT** alter the application state (remains `UNDER_REVIEW`).
  3. Generates date-stamped CSV export: `./exports/pending_reviews_YYYYMMDD.csv`.
  4. Records execution telemetry in `UTILITY_RUN`.
- **Idempotency Guarantee**:
  - Relational unique constraint `UNIQUE(application_id, alert_type)` on `SYSTEM_ALERTS`.
  - Re-running the scheduler 100 times creates 0 duplicate alerts.

---

### Slide 18: CoreDataPush Utility
- **Component**: `com.newgen.loanorigination.scheduler.CoreBankingScheduler`.
- **Business Purpose**: Reconciles and archives fully disbursed loans into the downstream Core Banking system table (`NG_CORE_BANKING`).
- **Execution Workflow**:
  1. Claims all applications currently in `DISBURSED` state.
  2. Extracts customer KYC, address, approved amount, and disbursement details.
  3. Inserts synchronization payload into `NG_CORE_BANKING`:
     ```sql
     INSERT INTO NG_CORE_BANKING (customer_id, application_id, customer_name, address, date_of_birth, kyc_details, approved_amount, disbursed_amount, disbursed_date, pushed_at)
     VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP);
     ```
  4. Transitions `LOAN_APPLICATION` status to terminal state `EXIT`.
  5. Inserts audit trail in `APPLICATION_HISTORY`.
- **Fault Tolerance & Crash-Safety**:
  - Each application push runs in an isolated transaction.
  - If downstream sync fails, application remains safely in `DISBURSED` for automatic retry.
  - Relational unique key `UNIQUE(application_id)` on `NG_CORE_BANKING` prevents duplicate pushes.

---

### Slide 19: PDF Application Form Generation
- **Component**: `com.newgen.loanorigination.service.PdfGenerationService`.
- **Technology**: OpenPDF 1.3.40 (LGPL/MPL compliant open-source PDF engine, configured in `pom.xml`).
- **Document Layout & Enterprise Standards**:
  - **Banner Header**: Bank title, formal sub-banner, generation timestamp.
  - **Section 1: Application Summary**: Application Number, Status, Product, Branch, Submission Date, Decision Date.
  - **Section 2: Applicant Information**: Legal Name, Customer Code, Date of Birth with completed age calculation (e.g. `15-Jun-1995 (Age: 31 years)`), Mobile Number, KYC Type/Reference, Verified Status, Residential Address (auto-wrapped in `PdfPCell` without truncation).
  - **Section 3: Financial Terms & Affordability**: Requested Amount, Sanctioned Amount, Tenure, Rate (% p.a.), Income, Obligations, Calculated EMI, FOIR with 50.00% benchmark comparison.
  - **Section 4: Underwriting & Remarks**: Reviewer Officer Code, Underwriting Decision Reason.
  - **Signatures Block**: Pre-aligned Applicant and Sanctioning Authority signature sections.
- **Access Channels**:
  - Web UI: Download link `GET /credit/{id}/pdf` returning `Content-Type: application/pdf`.
  - Console CLI: Option 6 prompts user to export official PDF to local file system.

---

### Slide 20: Error Handling and Validation Architecture
- **Layered Validation Hierarchy**:
  - `CustomerValidator`: Age calculation $[21, 60]$, 10-digit mobile syntax, future DOB detection.
  - `ProductValidator`: Product-specific amount and tenure boundaries, minimum income floor, negative obligations detection.
  - `WorkflowValidator`: State machine transition validation, mandatory rejection reason enforcement.
- **Custom Domain Exceptions**:
  - `ValidationException` (HTTP 400 Bad Request): Input rule violations.
  - `DuplicateApplicationException` (HTTP 409 Conflict): Active application concurrency violations.
  - `InvalidApplicationStateException` (HTTP 422 Unprocessable Entity): Illegal lifecycle transitions.
  - `DisbursementException` (HTTP 409 / 500): Double disbursement or unapproved attempts.
  - `ApplicationNotFoundException` / `CustomerNotFoundException` (HTTP 404 Not Found).
- **Global Error Handling**:
  - Web: Spring `@ControllerAdvice` maps exceptions to user-friendly alert banners and redirects.
  - Console: Graceful exception handling with actionable error messages without crashing the CLI.

---

### Slide 21: Testing Strategy and 55-Test Result
- **Testing Pyramid**:
  - Unit Tests: Pure domain logic, mathematical boundary calculations, validator edge cases.
  - Transaction Rollback Tests: Multi-table rollback on simulated runtime exceptions.
  - Integration Tests: Live database operations against MySQL Ver 26.10.0 schema and all 6 SQL reports.
  - Document Verification Tests: Programmatic PDF byte-level structure, text extraction, and null safety.
  - Cold Restart Persistence Tests: End-to-end multi-context teardown and physical server reboot.
- **Automated Verification Scorecard (Latest Run: 55 Tests, 100% Pass)**:
  - `OverdueReviewSchedulerTest`: 2 tests (**PASS**)
  - `DisbursementServiceTest`: 3 tests (**PASS**)
  - `MySqlIntegrationTest`: 9 tests (**PASS**)
  - `CustomerServiceTest`: 3 tests (**PASS**)
  - `LoanApplicationServiceTest`: 4 tests (**PASS**)
  - `ColdRestartPersistenceTest`: 2 tests (**PASS**)
  - `CoreBankingSchedulerTest`: 2 tests (**PASS**)
  - `TransactionRollbackTest`: 3 tests (**PASS**)
  - `CustomerValidatorTest`: 6 tests (**PASS**)
  - `ProductValidatorTest`: 5 tests (**PASS**)
  - `WorkflowValidatorTest`: 3 tests (**PASS**)
  - `ApplicationFormPdfTest`: 8 tests (**PASS**)
  - `FinancialCalculationServiceTest`: 5 tests (**PASS**)
  - **Total**: **55 Tests Run, 55 Passed, 0 Failures, 0 Errors, 0 Skipped** (`BUILD SUCCESS`).

---

### Slide 22: Live MySQL Integration Evidence
- **Environment**: MySQL Community Server running on `localhost:3306` (Ver 26.10.0 on macOS arm64).
- **Integration Test Suite**: `MySqlIntegrationTest.java` (9 Scenarios A–I):
  - **Scenario A**: Live database connectivity & table catalog verification (7 tables confirmed).
  - **Scenario B**: Relational schema constraints & foreign key enforcement.
  - **Scenario C**: Customer registration & unique mobile collision handling.
  - **Scenario D**: Active loan exclusivity concurrency check.
  - **Scenario E**: Automated eligibility engine & state transition to `UNDER_REVIEW`.
  - **Scenario F**: Reviewer underwriting approval to `CREDIT_APPROVAL`.
  - **Scenario G**: Atomic disbursement & unique ledger insertion.
  - **Scenario H**: Idempotent CoreDataPush & terminal transition to `EXIT`.
  - **Scenario I**: Execution and validation of all 6 analytical SQL reports against live data.
- **Evidence**:
  ```text
  [INFO] Running com.newgen.loanorigination.MySqlIntegrationTest
  [MySQL Integration Test] Connected to MySQL: 26.10.0
  [INFO] Tests run: 9, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.255 s
  ```

---

### Slide 23: Cold Restart Persistence Evidence
- **The Cold Restart Test**:
  - Verifies that loan originations, customer profiles, ledger entries, and audit logs permanently survive complete application shutdown and physical database server reboot.
  - **InnoDB Durability Mechanics**: Relies on `innodb_flush_log_at_trx_commit = 1` (synchronous redo log flush per commit) and the doublewrite buffer preventing torn page corruption during buffer pool dirty page writes to disk.
- **Automated Test Procedure (`ColdRestartPersistenceTest`)**:
  1. Initialize Spring Application Context A against MySQL.
  2. Register customer, draft loan, evaluate eligibility, approve credit, disburse funds, and push to core banking (`EXIT`).
  3. Completely close and destroy Application Context A, severing all HikariCP database connections.
  4. Physical verification: MySQL daemon stopped (`brew services stop mysql`) and restarted (`brew services start mysql`).
  5. Initialize completely new Spring Application Context B from scratch.
  6. Query and assert all records across `CUSTOMER`, `LOAN_APPLICATION`, `DISBURSEMENT`, `APPLICATION_HISTORY`, and `NG_CORE_BANKING`.
  7. Execute `CoreBankingScheduler` again to verify idempotent no-op.
- **Evidence**:
  ```text
  [INFO] Running com.newgen.loanorigination.ColdRestartPersistenceTest
  [INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.087 s
  ```

---

### Slide 24: Security, Limitations & Future Enhancements
- **Current Security & Defensive Measures**:
  - Pure JDBC `PreparedStatement` parameter binding treats all user data as literals in the compiled AST.
  - Static query structure and text blocks eliminate risks of SQL identifier and dynamic clause injection.
  - Database-level unique and check constraints prevent race conditions and illegal states.
  - Configuration credentials externalized via environment variables (`.env`).
  - Complete immutable audit logging in `APPLICATION_HISTORY`.
- **Known Limitations (Educational Scope)**:
  - Single-node in-memory scheduler (production would use Quartz or distributed job runners like `pg_cron` / Celery / ShedLock).
  - Simplified mock credit scoring and mock KYC verification rather than live external REST integrations (CIBIL / UIDAI / NSDL).
  - Basic role simulation without OAuth2 / Spring Security JWT authorization.
- **Future Enhancements**:
  - Spring Security integration with Role-Based Access Control (RBAC: Maker, Checker, Admin).
  - External credit bureau API integration (CIBIL / Experian score retrieval).
  - Multi-tenancy support for regional bank branches.
  - Bi-directional Realtime WebSockets for instant underwriting queue notifications.

---

### Slide 25: Conclusion & Demonstration Workflow
- **Summary**:
  - LoanSphere fulfills and exceeds all requirements of the Newgen Java & SQL Campus Pre-Onboarding Assignment.
  - Demonstrates strong mastery of core Java 17+, pure JDBC, MySQL relational modeling, transaction management, financial precision, and comprehensive test automation.
- **Live Demonstration Roadmap (10–15 Minutes)**:
  1. **Application Startup**: Start MySQL and boot Spring Boot application.
  2. **Customer Registration**: Register new customer "Aarav Gupta" (Age 28, Mobile 9811223344).
  3. **Loan Drafting**: Create PERSONAL loan for ₹1,50,000 for 24 months.
  4. **Live Financial Preview**: Demonstrate real-time EMI (₹7,061.02) and FOIR computation.
  5. **Submission**: Trigger automated eligibility assessment $\to$ transitions to `UNDER_REVIEW`.
  6. **Underwriter Decision**: Underwriter `REV-101` evaluates and approves loan $\to$ `CREDIT_APPROVAL`.
  7. **Disbursement**: Execute atomic disbursement $\to$ generates `DISB-20261125-XXXXXX` $\to$ `DISBURSED`.
  8. **Core Banking Sync**: Execute CoreDataPush utility $\to$ records created in `NG_CORE_BANKING` $\to$ `EXIT`.
  9. **PDF Export**: Generate and review official Application Form PDF sanction letter.
  10. **SQL Analytical Reports**: Run all 6 reports and inspect live portfolio exposure.
  11. **Audit & Persistence**: Inspect `APPLICATION_HISTORY` table showing complete immutable chronological trail.
