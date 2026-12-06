# Technical Evaluation Preparation Guide
## Pre-Onboarding Campus Technical Evaluation | Newgen Software Technologies Ltd.
**Project Name**: LoanSphere – Mini Loan Origination System (LOS)  
**Target Audience**: Candidate preparing for technical defense before Newgen Evaluation Committee  

---

## 1. Architectural & Technical Defense Core Topics

### 1.1 Why Java and Spring Boot Were Selected
- **Java 17 (Target Compatibility)**:
  - Configured as the project compilation target (`<java.version>17</java.version>` with `<release>17</release>` in `pom.xml`), verified compiling and executing on local OpenJDK 27.0.1.1 (Homebrew vendor on macOS arm64).
  - Strong, static type safety critical for financial systems where monetary types and lifecycle states must not fail at runtime.
  - Modern language enhancements utilized in LoanSphere:
    - **Records**: Compact, immutable DTOs and projection carriers.
    - **Enhanced Switch Expressions**: Exhaustive pattern matching across domain enums (`LoanStatus`, `ProductType`, `KycType`).
    - **Text Blocks (`"""`)**: Clean, readable multi-line SQL queries in DAO implementations without string concatenation.
    - **`java.time` API (`LocalDate`, `LocalDateTime`, `ChronoUnit`, `Period`)**: Eliminates the thread-safety and timezone bugs inherent in legacy `java.util.Date`.
- **Spring Boot 3.3.5**:
  - Provides enterprise-grade Inversion of Control (IoC) and Dependency Injection (DI) to decouple controllers, services, and DAOs.
  - Native integration with HikariCP high-performance connection pooling.
  - Built-in declarative transaction management via `PlatformTransactionManager`.
  - Lightweight embedded Tomcat container for rapid zero-configuration deployment.
  - Spring Boot CLI / ApplicationRunner support enabling seamless dual-mode execution (Web Dashboard & Console CLI).

---

### 1.2 Why Pure JDBC & JdbcTemplate Were Used Instead of JPA/Hibernate
- **Strict Compliance with Assignment Specifications**:
  - The Newgen assignment explicitly mandates direct SQL mastery and raw JDBC data access to evaluate SQL query construction, index awareness, transaction management, and connection handling.
- **Role of Spring `JdbcTemplate`**:
  - Spring's `JdbcTemplate` is not an ORM; it is a thin convenience wrapper built directly on core Java JDBC (`java.sql.Connection`, `java.sql.PreparedStatement`, `java.sql.ResultSet`).
  - It eliminates tedious, error-prone boilerplate (managing connection lifecycles, opening and closing statements/result sets, and translating low-level `SQLException` into Spring's unchecked `DataAccessException` hierarchy).
  - Crucially, all SQL statements, parameter bindings (`?`), relational schema designs, and object mappings via `RowMapper` remain 100% explicit in dedicated DAO classes.
- **Elimination of ORM Abstraction Overhead**:
  - **No Hidden Queries / N+1 Problems**: In JPA, traversing entity relationships often triggers unexpected cascading queries. In pure JDBC/DAO operations, every executed query is transparent and deliberate.
  - **No Dirty Checking / Detached Entity Surprises**: Updates occur only when an explicit `UPDATE` SQL statement is executed.
  - **Zero LazyInitializationException**: Because data is eagerly mapped into immutable POJOs/Records via `RowMapper`, entities are fully populated upon leaving the DAO layer.
- **Deterministic Transaction and Lock Semantics**:
  - Direct control over row-level locks (`FOR UPDATE`), commit boundaries, and isolation levels without ORM first-level or second-level session cache interference.

---

### 1.3 How `PreparedStatement` Prevents SQL Injection (and its Scope)
- **Mechanism of Protection**:
  1. **Two-Stage Processing (Compile vs. Execute)**:
     - When using `PreparedStatement`, the parameterized SQL statement template is transmitted to the database engine first:
       ```sql
       SELECT * FROM CUSTOMER WHERE mobile_number = ?
       ```
     - The database parses, compiles, and generates an optimized query execution plan *before* any parameter values are bound.
  2. **Parameter Separation as Literal Data**:
     - When `pstmt.setString(1, userInput)` (or `jdbcTemplate.query(sql, rowMapper, userInput)`) is executed, the parameter is transmitted as literal data across the wire, never as executable SQL tokens.
     - Even if user input contains `' OR '1'='1' --` or `'; DROP TABLE CUSTOMER; --`, the database engine matches the column value against that exact literal character sequence. The syntactic structure of the pre-compiled AST (Abstract Syntax Tree) cannot be altered.
- **Crucial Boundary: What Parameter Binding Does NOT Protect Against**:
  - `PreparedStatement` parameter binding (`?`) protects **user-supplied data literals** (such as strings, numbers, dates).
  - Parameter markers (`?`) **cannot** be used for SQL identifiers (table names, column names) or structural clauses (such as dynamic `ORDER BY ASC/DESC` or dynamic `JOIN` conditions). If an application dynamically constructs SQL strings by concatenating untrusted input into table/column positions, SQL injection remains possible despite using `PreparedStatement`.
  - **Defense in LoanSphere**: All SQL query templates in `com.newgen.loanorigination.dao` use static string constants/text blocks where table names, column names, and sorting clauses are hardcoded. User inputs are bound strictly through parameterized placeholders (`?`), ensuring robust injection protection across all data entry points.

---

### 1.4 How `BigDecimal` Is Used for Financial Calculations
- **The Binary Floating-Point Problem**:
  - Primitive types `float` and `double` use IEEE 754 binary floating-point representation. Many decimal fractions (such as `0.1` or `0.01`) cannot be represented exactly in binary powers of two, leading to precision loss:
    $$0.1 + 0.2 = 0.30000000000000004$$
  - In banking, accumulated fractional penny errors violate regulatory guidelines, disrupt general ledger reconciliation, and cause rounding drift.
- **LoanSphere Precision Strategy**:
  - All monetary columns (`requested_amount`, `approved_amount`, `proposed_emi`, `monthly_net_income`, `existing_monthly_obligations`) use Java `BigDecimal` and MySQL `DECIMAL(15,2)`.
  - Intermediate fractions (such as monthly interest rate $r = \frac{\text{annualRate}}{1200}$) are calculated with a 16-digit precision context: `MathContext.DECIMAL64`.
  - Final EMI, FOIR, and currency amounts are rounded using `RoundingMode.HALF_UP` to exactly 2 decimal places.

---

### 1.5 How EMI and FOIR Are Calculated

#### 1. Equated Monthly Installment (EMI)
- **Reducing Balance Formula**:
  $$\text{EMI} = P \times r \times \frac{(1+r)^n}{(1+r)^n - 1}$$
  Where:
  - $P$ = Principal loan amount (`BigDecimal`).
  - $r = \frac{\text{Annual Interest Rate}}{12 \times 100}$ (Monthly fractional rate, e.g., $12.00\% / 1200 = 0.01$).
  - $n$ = Loan tenure in months (`int`).
- **Edge Case (Zero Interest)**:
  - If $r = 0$, $\text{EMI} = \frac{P}{n}$.
- **Verification Example**:
  - $P = \text{₹}1,00,000.00$, $n = 12$, Rate $= 12.00\%$ ($r = 0.01$).
  - $(1 + 0.01)^{12} = (1.01)^{12} \approx 1.12682503013$.
  - $\text{Numerator} = 100000 \times 0.01 \times 1.12682503013 = 1126.82503013$.
  - $\text{Denominator} = 1.12682503013 - 1 = 0.12682503013$.
  - $\text{EMI} = \frac{1126.82503013}{0.12682503013} = \mathbf{₹8,884.88}$ (Exact match to assignment benchmark).

#### 2. Fixed Obligation to Income Ratio (FOIR)
- **Formula**:
  $$\text{FOIR} = \frac{\text{Existing Monthly Obligations} + \text{Proposed EMI}}{\text{Net Monthly Income}} \times 100$$
- **Policy Rule**:
  - $\text{FOIR} \le 50.00\% \implies \textbf{Eligible}$ (Application accepted into underwriting).
  - $\text{FOIR} > 50.00\% \implies \textbf{Ineligible}$ (Automatic rejection).
- **Verification Examples**:
  - Net Income = ₹30,000.00, Obligations = ₹5,000.00, EMI = ₹8,884.88:
    $$\text{Total Monthly Debt} = 5,000.00 + 8,884.88 = 13,884.88$$
    $$\text{FOIR} = \frac{13884.88}{30000.00} \times 100 = \mathbf{46.28\%} \le 50.00\% \implies \textbf{PASS}$$
  - Net Income = ₹30,000.00, Obligations = ₹7,000.00, EMI = ₹8,884.88:
    $$\text{Total Monthly Debt} = 7,000.00 + 8,884.88 = 15,884.88$$
    $$\text{FOIR} = \frac{15884.88}{30000.00} \times 100 = \mathbf{52.95\%} > 50.00\% \implies \textbf{FAIL}$$

---

### 1.6 How `@Transactional` Works in Spring
- **Proxy-Based Interception**:
  - When a bean method is annotated with `@Transactional`, Spring creates a dynamic AOP proxy around that bean.
  - Upon method invocation, the `TransactionInterceptor`:
    1. Intercepts the call before entering the method.
    2. Obtains a database connection from the `DataSourceTransactionManager`.
    3. Disables auto-commit mode: `connection.setAutoCommit(false)`.
    4. Binds the connection to the current execution thread via `TransactionSynchronizationManager`.
    5. Invokes the target business method.
    6. If the method completes normally, executes `connection.commit()`.
    7. If an unhandled `RuntimeException` or `Error` is thrown, executes `connection.rollback()`.
    8. Resets connection properties and returns the connection to the HikariCP pool in a `finally` block.

---

### 1.7 How Transaction Rollback Was Tested
- **Test Class**: `com.newgen.loanorigination.TransactionRollbackTest`.
- **Test Scenarios**:
  1. **Application Creation Rollback**:
     - During `LoanApplicationService.createDraftApplication()`, the service attempts to insert into `LOAN_APPLICATION` and then insert an initial audit row into `APPLICATION_HISTORY`.
     - In the test, `ApplicationHistoryDAO` is configured to throw an intentional `DataAccessException` during the audit step.
     - **Assertion**: Both tables are checked immediately after the exception. Result: 0 rows in `LOAN_APPLICATION` and 0 rows in `APPLICATION_HISTORY`. The application insert was completely rolled back.
  2. **Disbursement Multi-Table Rollback**:
     - During `DisbursementService.disburseLoan()`, three operations occur:
       a) Insert into `DISBURSEMENT`.
       b) Update `LOAN_APPLICATION` status to `DISBURSED`.
       c) Insert into `APPLICATION_HISTORY`.
     - An artificial failure is injected prior to history insertion.
     - **Assertion**: Result: 0 rows in `DISBURSEMENT`, `LOAN_APPLICATION` remains in `CREDIT_APPROVAL`, and 0 rows in `APPLICATION_HISTORY`.
  3. **Successful Commit State**:
     - Verifies that when no exception occurs, all 3 tables reflect committed state atomically.

---

### 1.8 How MySQL Persistence and InnoDB Durability Work Across Cold Restarts
- **ACID Durability in MySQL InnoDB Engine**:
  - Durability is governed by database configuration parameters, primarily `innodb_flush_log_at_trx_commit`:
    - **`innodb_flush_log_at_trx_commit = 1` (Default & ACID compliant)**: The redo log buffer is written to the redo log file on disk and a synchronous `fsync()` system call is issued at every transaction commit. Even in the event of an operating system crash or server power failure, committed transactions are guaranteed to be recovered.
    - **`innodb_flush_log_at_trx_commit = 0 or 2` (Performance tradeoff modes)**: Redo logs are written or flushed periodically (typically once per second). An abrupt power failure in these modes can result in up to 1 second of committed transactions being lost.
  - **Crash Recovery & The Doublewrite Buffer**:
    - During normal operation, modified pages reside in the in-memory Buffer Pool.
    - In the event of a crash, MySQL replays unapplied changes from the redo log (Write-Ahead Logging / WAL) during initialization.
    - To protect against partial/torn page writes during an OS or hardware crash while flushing dirty buffer pool pages to `.ibd` tablespace files, InnoDB writes pages to a contiguous disk structure called the **Doublewrite Buffer** before writing to the data files.
- **Cold Restart Persistence Verification in LoanSphere**:
  - Verified programmatically in `ColdRestartPersistenceTest` and physically via `brew services stop mysql` $\to$ cold shutdown $\to$ `brew services start mysql` against MySQL Community Server Ver 26.10.0.
  - Because `innodb_flush_log_at_trx_commit = 1` was active, all committed records across `CUSTOMER`, `LOAN_APPLICATION`, `DISBURSEMENT`, `APPLICATION_HISTORY`, and `NG_CORE_BANKING` survived physical server shutdowns and connection pool destructions with 100% data fidelity.

---

### 1.9 How Schedulers Work in LoanSphere
- **Two Background Daemons**:
  1. `OverdueReviewScheduler`:
     - Configured via Spring `@Scheduled(cron = "${loansphere.scheduler.overdue.cron:0 0 0 * * ?}")`.
     - Inspects all applications where `status = 'UNDER_REVIEW'` and `DATEDIFF(businessDate, submittedAt) > 2`.
     - Writes alert to `SYSTEM_ALERTS` and exports CSV to `./exports`.
     - Does not change application status.
  2. `CoreBankingScheduler` (CoreDataPush):
     - Configured via Spring `@Scheduled(fixedDelayString = "${loansphere.scheduler.corepush.fixed-delay-ms:5000}")`.
     - Claims all `DISBURSED` applications and copies KYC and disbursement details into `NG_CORE_BANKING`.
     - Advances application status to `EXIT`.
- **Manual Trigger Support**:
  - Both schedulers expose public trigger methods (`runOverdueCheck()`, `processPendingCoreBankingPushes()`) exposed through Web endpoints (`/utilities/run-overdue`, `/utilities/run-corepush`) and Console CLI menus (Options 9 and 10).

---

### 1.10 How Duplicate Disbursement Is Prevented
- **Defense in Depth (Triple Guard)**:
  1. **Application Layer Pre-Check**:
     `DisbursementService` checks `disbursementDAO.findByApplicationId(applicationId)` and asserts that status is strictly `CREDIT_APPROVAL`. If already disbursed, throws `DisbursementException`.
  2. **Database Primary Key / Unique Constraint**:
     In table `DISBURSEMENT`, `application_id` has a `UNIQUE` constraint:
     ```sql
     CONSTRAINT uk_disb_application UNIQUE (application_id)
     ```
     Any concurrent attempt to insert a second disbursement for the same application immediately fails at the database engine level with a `MySQLIntegrityConstraintViolationException`.
  3. **Unique Disbursement Reference**:
     Column `disbursement_reference` has a `UNIQUE` constraint:
     ```sql
     CONSTRAINT uk_disb_reference UNIQUE (disbursement_reference)
     ```

---

### 1.11 How CoreDataPush Ensures Idempotency
- **Definition of Idempotency**:
  - An operation is idempotent if executing it multiple times produces the exact same outcome as executing it once, with zero unintended side effects.
- **Implementation in `CoreBankingScheduler`**:
  1. The table `NG_CORE_BANKING` defines a unique constraint on `application_id`:
     ```sql
     CONSTRAINT uk_cb_application UNIQUE (application_id)
     ```
  2. Before inserting, the worker checks if `coreBankingDAO.existsByApplicationId(applicationId)`.
  3. If already present in `NG_CORE_BANKING`, the scheduler logs a warning:
     `Application APP-XXX already exists in NG_CORE_BANKING. Moving directly to EXIT.`
     and ensures the application is in `EXIT` status without inserting a duplicate record.
  4. If a duplicate insert is attempted, the database unique key violation is caught gracefully, guaranteeing zero duplicate ledger entries.

---

### 1.12 How PDF Generation Works
- **Library**: OpenPDF 1.3.40 (specified via `<openpdf.version>1.3.40</openpdf.version>` in `pom.xml`; fully open source under LGPL/MPL).
- **Architecture**:
  - `PdfGenerationService.generateSanctionLetter(LoanApplication app)` creates a `Document` with standard A4 margins.
  - Writes to a `ByteArrayOutputStream`.
  - Uses nested `PdfPTable` and `PdfPCell` with explicit relative column widths.
  - Automatically wraps long customer names and addresses across multiple lines without text clipping.
  - Incorporates bank branding, customer KYC, calculated EMI, FOIR benchmark analysis, underwriting sign-offs, and pre-aligned applicant signature blocks.
  - Emits byte array returned via Spring MVC endpoint `GET /credit/{id}/pdf` with headers:
    - `Content-Type: application/pdf`
    - `Content-Disposition: attachment; filename="ApplicationForm_{appNo}.pdf"`
  - Console CLI Option 6 allows writing the byte stream directly to a local disk file.

---

### 1.13 How Each SQL Report Works
- **Report 1: Application Register**:
  - Dynamic filtering on `product_type` and `status` using ANSI-safe parameter binding:
    `WHERE (? IS NULL OR ? = '' OR la.product_type = ?) AND (? IS NULL OR ? = '' OR la.status = ?)`
- **Report 2: Product Pipeline**:
  - Aggregation using `COUNT(la.application_id)` and `SUM(la.requested_amount)` grouped by `(product_type, status)` and `(branch_code, branch_name, product_type)`.
- **Report 3: Disbursement Summary**:
  - Aggregates disbursed funds over user-provided start/end date ranges:
    `WHERE d.disbursed_at >= ? AND d.disbursed_at <= ? GROUP BY DATE_FORMAT(d.disbursed_at, '%Y-%m'), branch_code`
- **Report 4: Overdue Reviews**:
  - Identifies applications waiting for reviewer action for more than 2 calendar days:
    `WHERE la.status = 'UNDER_REVIEW' AND DATEDIFF(?, DATE(la.submitted_at)) > 2`
- **Report 5: Customers Without Disbursement**:
  - Anti-join pattern using correlated `NOT EXISTS`:
    `WHERE NOT EXISTS (SELECT 1 FROM LOAN_APPLICATION la2 JOIN DISBURSEMENT d ON la2.application_id = d.application_id WHERE la2.customer_id = c.customer_id)`
  - Returns customers who registered and applied but never reached disbursement.
- **Report 6: Repeat Applicants**:
  - Identifies multi-loan applicants using `GROUP BY c.customer_id, c.customer_code, c.full_name, c.mobile_number HAVING COUNT(la.application_id) > 1`.

---

### 1.14 Explaining All Seven Tables and Their Relationships
1. **`CUSTOMER`**: Parent master entity storing KYC, address, verified DOB, and unique 10-digit mobile.
2. **`LOAN_APPLICATION`**: Child of `CUSTOMER` via `customer_id`. Stores product parameters, calculated EMI/FOIR, underwriting status, reviewer codes, and approval amounts.
3. **`DISBURSEMENT`**: Child of `LOAN_APPLICATION` via `application_id`. Enforces 1:1 relationship via `UNIQUE(application_id)` and holds unique disbursement reference.
4. **`APPLICATION_HISTORY`**: Child of `LOAN_APPLICATION` via `application_id` (1:N). Immutable append-only audit trail logging every action, old status, new status, timestamp, and user remarks.
5. **`SYSTEM_ALERTS`**: Child of `LOAN_APPLICATION` via `application_id` (1:N). Holds automated alerts such as `REVIEW_OVERDUE`. Unique on `(application_id, alert_type)`.
6. **`UTILITY_RUN`**: Independent telemetry table recording daemon executions (start, end, result, records processed, error messages).
7. **`NG_CORE_BANKING`**: Downstream archival table linked to `CUSTOMER` (`customer_id`) and `LOAN_APPLICATION` (`application_id` UNIQUE). Simulates the core banking general ledger.

---

## 2. Realistic Evaluator Questions & High-Scoring Model Answers

### Q1: "Why did you use `Period.between` instead of dividing epoch milliseconds or days by 365.25 for age calculation?"
> **Model Answer**:  
> "Using 365.25 or dividing epoch milliseconds introduces leap-year approximation drift and calendar edge-case errors. For example, a candidate born on a leap day or at the exact boundary of a 365/366 day year could have their age miscalculated by a fraction of a day. `Period.between(dob, businessDate).getYears()` uses the Gregorian calendar rules defined in ISO-8601 to compute exact completed calendar years. This guarantees that an applicant turns 21 on the exact midnight of their 21st birthday, matching statutory banking compliance."

---

### Q2: "In your `ReportDAOImpl`, why do you write `COALESCE(SUM(requested_amount), 0.00)` instead of plain `SUM(requested_amount)`?"
> **Model Answer**:  
> "In standard SQL, if an aggregation query matches zero rows or all values in a group are `NULL`, the `SUM()` function evaluates to `NULL` rather than `0`. If Java attempts to map a SQL `NULL` directly into a primitive or attempts arithmetic on a `null` `BigDecimal`, it results in a `NullPointerException` or presentation display errors. `COALESCE(SUM(...), 0.00)` guarantees that the database returns a non-null `0.00`, ensuring type-safety and presentation reliability."

---

### Q3: "What prevents two concurrent requests from creating two active applications for the same customer and product?"
> **Model Answer**:  
> "First, at the service layer, `LoanApplicationService.createDraftApplication` queries the database for any existing application where `status IN ('DRAFT', 'UNDER_REVIEW', 'CREDIT_APPROVAL')` using the indexed lookup `idx_loan_app_active_check (customer_id, product_type, status)`.  
> Second, to handle concurrent race conditions, the check and insert occur within a managed transaction with isolation. If two requests slip through simultaneous application checks, the second insert can be bounded by a database unique partial index or caught during transaction verification, preventing duplicate active pipeline pollution."

---

### Q4: "What happens if the application server crashes while `CoreBankingScheduler` is halfway through processing 10 disbursed applications?"
> **Model Answer**:  
> "The `CoreBankingScheduler` processes each application within its own isolated, atomic transaction (`processSingleCoreBankingPush`). If the server crashes on the 5th application:
> - Applications 1 through 4 have already committed both their insertion into `NG_CORE_BANKING` and their status update to `EXIT`.
> - Application 5 rolls back completely because its transaction was uncommitted; its status remains `DISBURSED` in `LOAN_APPLICATION` and no row exists in `NG_CORE_BANKING`.
> - Applications 6 through 10 remain untouched in `DISBURSED`.
> When the server recovers, the scheduler restarts, claims all remaining applications in `DISBURSED` (including Application 5), and successfully processes them without any data duplication or orphan records."

---

### Q5: "Why did you choose `MathContext.DECIMAL64` instead of `MathContext.UNLIMITED` when calculating the monthly interest rate?"
> **Model Answer**:  
> "In `BigDecimal` arithmetic, dividing by a non-terminating divisor (such as dividing an annual rate of 10% by 12, which yields $0.00833333333...$) with `MathContext.UNLIMITED` throws an immediate `ArithmeticException: Non-terminating decimal expansion; no exact representable decimal result`. Using `MathContext.DECIMAL64` provides 16 digits of IEEE 754R decimal floating-point precision, ensuring smooth, highly accurate intermediate division while avoiding runtime arithmetic exceptions."

---

### Q6: "Can you explain why the overdue review utility does not change the loan status from `UNDER_REVIEW` to another state?"
> **Model Answer**:  
> "In institutional loan origination, an application being overdue in underwriting is an SLA (Service Level Agreement) operational warning, not a rejection or credit event. Changing the status to something else would illegally remove the application from the underwriting queue and prevent credit officers from approving it. Therefore, LoanSphere maintains separation of concerns: the application status remains `UNDER_REVIEW`, while an alert record is logged in `SYSTEM_ALERTS` and a CSV exception list is generated for management oversight."
