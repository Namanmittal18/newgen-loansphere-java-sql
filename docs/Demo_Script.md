# LoanSphere – Live Demonstration Guide & Script
## 10–15 Minute Evaluator Demonstration Walkthrough
**Project**: LoanSphere (Mini Loan Origination System)  
**Assignment**: Newgen Java & SQL Campus Pre-Onboarding Assignment  
**Target Duration**: 10–15 Minutes  

---

## 1. Demonstration Strategy & Prerequisites

### 1.1 Non-Destructive Principles
- **Preservation of Existing Data**: This script utilizes a designated demonstration customer (`Aarav Verma`, Mobile: `9811223399`) and new application numbers. It does **not** truncate tables or overwrite the pre-existing seed records (Customers 1–8 and Applications 1–8).
- **Dual Presentation Modes**: The evaluator can follow either the **Enterprise Web Dashboard** (`http://localhost:8080`) or the **Menu-Driven Console Application** (`LoanOriginationConsoleApp`). Both options are detailed side-by-side with exact SQL validation queries.

### 1.2 Demonstration Timeline Breakdown
| Time Elapsed | Segment | Focus Area |
| :---: | :--- | :--- |
| **00:00 – 01:30** | Step 1: System Boot & Architecture Check | Start app, verify connection pool & database status |
| **01:30 – 03:00** | Step 2: Customer Registration & Validation | Register customer, demonstrate Age $[21, 60]$ & unique mobile |
| **03:00 – 04:30** | Step 3: Loan Application Drafting | Input financial variables, show live preview |
| **04:30 – 06:00** | Step 4: Mathematical Calculation | Explain reducing-balance EMI & FOIR $\le 50.00\%$ |
| **06:00 – 07:15** | Step 5: Application Submission | Automated eligibility validation $\to$ `UNDER_REVIEW` |
| **07:15 – 08:30** | Step 6: Reviewer Underwriting | Staff review, mandatory comments, approval $\to$ `CREDIT_APPROVAL` |
| **08:30 – 09:45** | Step 7: Atomic Disbursement | Unique reference generation, ledger update $\to$ `DISBURSED` |
| **09:45 – 10:45** | Step 8: CoreDataPush Integration | Synchronize to `NG_CORE_BANKING` $\to$ `EXIT` terminal state |
| **10:45 – 12:00** | Step 9: Official Sanction PDF | Download & inspect vector OpenPDF sanction letter |
| **12:00 – 13:30** | Step 10: Analytical SQL Reports | Execute all 6 parameterized reports |
| **13:30 – 15:00** | Step 11: Audit Trail & Data Fidelity | Query `APPLICATION_HISTORY` & discuss ACID guarantees |

---

## 2. Step-by-Step Demonstration Walkthrough

---

### Step 1: Start the Application

#### Web Mode
```bash
# Terminal 1: Launch Spring Boot Web Server
cd "/Users/namanmittal/Desktop/Java Project"
mvn spring-boot:run
```
- **Expected Console Output**:
  ```text
  HikariPool-1 - Added connection com.mysql.cj.jdbc.ConnectionImpl@...
  Tomcat started on port 8080 (http) with context path '/'
  Started LoanOriginationApplication in 1.842 seconds
  ```
- **Browser Action**: Open `http://localhost:8080/dashboard`.
  - **Visual Verification**: Executive Dashboard displays active portfolio cards, volume graphs, and navigation links.

#### Console Mode (Alternative)
```bash
# Terminal 2: Launch Console CLI
mvn clean compile exec:java -Dexec.mainClass="com.newgen.loanorigination.console.LoanOriginationConsoleApp"
```
- **Expected Output**: 13-Option Main Menu prompt.

---

### Step 2: Customer Registration & Validation

#### Web Walkthrough
1. Navigate to: `http://localhost:8080/customers/new` (or click **Customers** $\to$ **New Customer**).
2. Enter the following test details:
   - **Full Name**: `Aarav Verma`
   - **Date of Birth**: `1997-06-15` (Age 29 completed years; within $[21, 60]$ range)
   - **Mobile Number**: `9811223399` (Unique 10-digit number)
   - **Email**: `aarav.verma@example.com`
   - **Address Line**: `Flat 502, Orchid Towers, Golf Course Road`
   - **City**: `Gurugram`
   - **State**: `Haryana`
   - **Postal Code**: `122002`
   - **KYC Type**: `AADHAAR`
   - **KYC Reference**: `AADHAAR-9988-7766-5544`
3. Click **Register Customer**.

#### Console Walkthrough
- Choose Option `1` (Customer Management) $\to$ Option `1` (Register New Customer) $\to$ Input above values.

#### Database SQL Verification
```sql
SELECT customer_id, customer_code, full_name, date_of_birth, mobile_number, kyc_status 
FROM CUSTOMER 
WHERE mobile_number = '9811223399';
```
- **Expected Result**: 1 row returned with `kyc_status = 'VERIFIED'` and auto-generated `customer_code` like `CUST-YYYYMMDD-XXXX`. Note the assigned `customer_id` (e.g., `9`).

---

### Step 3: Create Loan Application (DRAFT)

#### Web Walkthrough
1. Navigate to: `http://localhost:8080/applications/new` (or click **Applications** $\to$ **New Application**).
2. Select:
   - **Customer**: `Aarav Verma (9811223399)`
   - **Loan Product**: `PERSONAL` (Interest rate auto-populates to `12.00%`)
   - **Branch**: `BR001 - Connaught Place, New Delhi`
   - **Requested Amount**: `100000.00` (₹1,00,000.00)
   - **Tenure**: `12` Months
   - **Net Monthly Income**: `30000.00` (₹30,000.00)
   - **Existing Obligations**: `5000.00` (₹5,000.00)

#### Console Walkthrough
- Choose Option `2` (Loan Application Creation) $\to$ Select customer ID $\to$ Select `1` (PERSONAL) $\to$ Enter `BR001`, `100000`, `12`, `30000`, `5000`.

---

### Step 4: Show Live Financial Calculation Preview

#### Mathematical Proof (Point out to Evaluator)
- Show the **Live Calculation Preview** box on screen:
  - **Proposed EMI**: `₹8,884.88`
    - Highlighting exact match with Newgen assignment benchmark:
      $$\text{EMI} = 100000 \times 0.01 \times \frac{(1.01)^{12}}{(1.01)^{12} - 1} = \mathbf{₹8,884.88}$$
  - **Proposed FOIR**: `46.28%`
    - Demonstrating formula derivation:
      $$\text{FOIR} = \frac{5,000.00 + 8,884.88}{30,000.00} \times 100 = \frac{13,884.88}{30,000.00} \times 100 = \mathbf{46.28\%} \le 50.00\%$$
  - **Eligibility Status**: Green badge displaying **"Eligible"**.
3. Click **Create DRAFT Application**.

#### Database SQL Verification
```sql
SELECT application_id, application_number, status, requested_amount, proposed_emi, foir_percentage 
FROM LOAN_APPLICATION 
WHERE customer_id = (SELECT customer_id FROM CUSTOMER WHERE mobile_number = '9811223399');
```
- **Expected Result**: 1 row returned with `status = 'DRAFT'`, `proposed_emi = 8884.88`, `foir_percentage = 46.28`. Note the `application_id` (e.g. `9`).

---

### Step 5: Submit the Application (Automated Eligibility Assessment)

#### Web Walkthrough
1. On the application details page (`http://localhost:8080/applications/9`), click the blue button: **Submit for Eligibility Assessment**.
2. **System Action**: Automated eligibility engine executes:
   - Applicant age: 29 years $\in [21, 60] \implies$ PASS.
   - Requested amount: ₹1,00,000 $\in [₹50,000, ₹5,00,000] \implies$ PASS.
   - Tenure: 12 months $\in [12, 60] \implies$ PASS.
   - Monthly income: ₹30,000 $\ge ₹20,000 \implies$ PASS.
   - Concurrency: Zero existing active applications $\implies$ PASS.
   - Affordability: $\text{FOIR} = 46.28\% \le 50.00\% \implies$ PASS.
3. Status advances to: **`UNDER_REVIEW`**.

#### Console Walkthrough
- Choose Option `3` (Application Submission) $\to$ Enter `application_id` $\to$ Confirm submission.

#### Database SQL Verification
```sql
SELECT status, submitted_at, eligible, eligibility_reasons 
FROM LOAN_APPLICATION 
WHERE application_id = 9;
```
- **Expected Result**: `status = 'UNDER_REVIEW'`, `eligible = 1`, `submitted_at` is populated with current timestamp.

---

### Step 6: Reviewer Underwriting Approval

#### Web Walkthrough
1. Navigate to: `http://localhost:8080/reviewer` (Reviewer Underwriting Queue).
2. Locate the application for `Aarav Verma` (Status: `UNDER_REVIEW`).
3. Click **Review Application** (`/reviewer/9`).
4. Enter Underwriting Details:
   - **Reviewer Code**: `REV-101`
   - **Decision**: Select `APPROVE`
   - **Decision Reason**: `Verified CIBIL credit score 765 and salary slip. Approved for full amount.`
5. Click **Submit Underwriting Decision**.
6. Status advances to: **`CREDIT_APPROVAL`**.

#### Console Walkthrough
- Choose Option `5` (Reviewer Decisions) $\to$ Choose application ID $\to$ Select `1` (APPROVE) $\to$ Enter `REV-101` and decision remarks.

#### Database SQL Verification
```sql
SELECT status, reviewer_code, approved_amount, decision_reason, approved_at 
FROM LOAN_APPLICATION 
WHERE application_id = 9;
```
- **Expected Result**: `status = 'CREDIT_APPROVAL'`, `reviewer_code = 'REV-101'`, `approved_amount = 100000.00`, `decision_reason` stored.

---

### Step 7: Simulated Loan Disbursement

#### Web Walkthrough
1. Navigate to: `http://localhost:8080/disbursement` (or click **Disbursement** on navbar).
2. Locate Application `9` (`Aarav Verma`, Approved Amount: ₹1,00,000.00).
3. Click the green button: **Execute Disbursement**.
4. **Instant Modal / Banner Confirmation**:
   - Application Number: `APP-YYYYMMDD-XXXX`
   - Customer: `Aarav Verma`
   - Disbursed Amount: `₹1,00,000.00`
   - Disbursement Reference: `DISB-YYYYMMDD-XXXXXX`
   - Timestamp: Current timestamp
5. Status advances to: **`DISBURSED`**.

#### Console Walkthrough
- Choose Option `7` (Simulated Disbursement) $\to$ Select application ID $\to$ Confirm disbursement.

#### Database SQL Verification
```sql
SELECT d.disbursement_id, d.disbursement_reference, d.amount, d.disbursed_at, la.status 
FROM DISBURSEMENT d
JOIN LOAN_APPLICATION la ON d.application_id = la.application_id
WHERE la.application_id = 9;
```
- **Expected Result**: Exactly 1 disbursement record created with unique reference `DISB-...` and `la.status = 'DISBURSED'`.

---

### Step 8: CoreDataPush Integration

#### Web Walkthrough
1. Navigate to: `http://localhost:8080/utilities` (Utilities & Schedulers Control Center).
2. Point out the two scheduled background workers:
   - Overdue Review Job
   - CoreDataPush Job (Automatic fixed delay of 5000 ms)
3. Click **Run CoreDataPush Now** (`POST /utilities/run-corepush`).
4. **Visual Feedback**: Success alert shows `Processed: 1, Disbursed loans synchronized to Core Banking`.
5. Status advances to terminal state: **`EXIT`**.

#### Console Walkthrough
- Choose Option `10` (Run CoreDataPush Now).

#### Database SQL Verification
```sql
SELECT core_banking_id, customer_name, kyc_details, approved_amount, disbursed_amount, pushed_at 
FROM NG_CORE_BANKING 
WHERE application_id = 9;

SELECT status FROM LOAN_APPLICATION WHERE application_id = 9;
```
- **Expected Result**: 1 row populated in `NG_CORE_BANKING` with customer KYC and disbursed amount; application status in `LOAN_APPLICATION` is **`EXIT`**.

---

### Step 9: Generate & Download Official Sanction PDF

#### Web Walkthrough
1. Navigate to: `http://localhost:8080/credit` (or view application details `/applications/9`).
2. Click **Download Application Form PDF** (or the red PDF icon).
3. The browser downloads: `ApplicationForm_APP-...pdf`.
4. Open the PDF in Acrobat / Preview and highlight to the evaluator:
   - **Bank Header & Logo Sub-banner**
   - **Application Details**: Status (`EXIT`), Branch, Submission and Sanction timestamps.
   - **Applicant Section**: Legal Name (`Aarav Verma`), DOB with exact age (`15-Jun-1997 (Age: 29 years)`), Mobile (`9811223399`), KYC verification status, auto-wrapped multi-line address.
   - **Financial Grid**: ₹1,00,000.00, 12 Months, 12.00% p.a., EMI `INR 8,884.88`, FOIR `46.28% (Limit: 50.00%)`.
   - **Underwriting Sign-Off**: Reviewer Code `REV-101`, Reviewer Remarks.
   - **Signature Blocks**: Pre-aligned Applicant and Sanctioning Authority signature sections.

#### Console Walkthrough
- Choose Option `6` (Credit Approval) $\to$ Select application ID $\to$ Answer `Y` to:
  `Do you want to export official Loan Application Form PDF? (Y/N): Y`
- PDF file written directly to disk.

---

### Step 10: Run the Six Analytical SQL Reports

#### Web Walkthrough
1. Navigate to: `http://localhost:8080/reports`.
2. Review the 6 live tabs:
   - **Report 1 (Application Register)**: Filter by `PERSONAL` and view all registered loans.
   - **Report 2 (Product Pipeline)**: Portfolio breakdown grouped by Product and Branch.
   - **Report 3 (Disbursement Summary)**: Branch-level reconciliation of disbursed funds.
   - **Report 4 (Overdue Reviews)**: Shows loans waiting $> 2$ days (Customer 6 `Sneha Verma`, waiting 4 days).
   - **Report 5 (Customers Without Disbursement)**: Anti-join showing drop-off customers.
   - **Report 6 (Repeat Applicants)**: Customer 3 `Rohan Mehta` displayed with 2 lifetime applications.

#### Direct SQL Query Verification
```sql
-- Report 4: Overdue Reviews
SELECT la.application_number, c.full_name, DATEDIFF(CURRENT_DATE(), DATE(la.submitted_at)) AS days_waiting
FROM LOAN_APPLICATION la JOIN CUSTOMER c ON la.customer_id = c.customer_id
WHERE la.status = 'UNDER_REVIEW' AND DATEDIFF(CURRENT_DATE(), DATE(la.submitted_at)) > 2;

-- Report 5: Customers Without Disbursement (Anti-join)
SELECT c.customer_code, c.full_name, c.mobile_number
FROM CUSTOMER c JOIN LOAN_APPLICATION la ON c.customer_id = la.customer_id
WHERE NOT EXISTS (
    SELECT 1 FROM LOAN_APPLICATION la2
    JOIN DISBURSEMENT d ON la2.application_id = d.application_id
    WHERE la2.customer_id = c.customer_id
);
```

---

### Step 11: Application History & Data Fidelity Verification

#### Web Walkthrough
- On the application view page (`/applications/9`), scroll to the bottom **Application Audit History** timeline.

#### Database SQL Verification
```sql
SELECT history_id, action, old_status, new_status, performed_by, remarks, performed_at 
FROM APPLICATION_HISTORY 
WHERE application_id = 9 
ORDER BY history_id ASC;
```
- **Expected Result**: Complete sequential lifecycle audit trail:
  1. `action = 'CREATE'`, `old_status = null`, `new_status = 'DRAFT'`.
  2. `action = 'SUBMIT'`, `old_status = 'DRAFT'`, `new_status = 'UNDER_REVIEW'`.
  3. `action = 'APPROVE'`, `old_status = 'UNDER_REVIEW'`, `new_status = 'CREDIT_APPROVAL'`.
  4. `action = 'DISBURSE'`, `old_status = 'CREDIT_APPROVAL'`, `new_status = 'DISBURSED'`.
  5. `action = 'CORE_PUSH'`, `old_status = 'DISBURSED'`, `new_status = 'EXIT'`.

#### Concluding Remarks for Evaluator
> "This concludes the live demonstration of LoanSphere. We have verified the full 7-stage lifecycle, mathematical EMI/FOIR precision, pure JDBC transaction boundaries, automated OpenPDF document generation, background scheduler reconciliation, and complete immutable relational audit trails."
