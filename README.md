# P2P-Payroll Platform (Ledger Console)

**[Live Platform ↗](https://p2p-payroll-platform.vercel.app) | [Source Code ↗](https://github.com/kamalpraneeth/p2p-payroll-platform)**

An enterprise Procure-to-Pay (P2P) and Payroll microservices platform designed for corporate finance departments. The platform integrates purchasing, invoicing, and payroll workflows into a single cohesive control room styled with a premium "Ledger Console" glassmorphic dark-mode aesthetic.

### 📐 Architecture Summary
The system is built as a set of decoupled, domain-driven microservices (`procurement-service`, `invoice-finance-service`, and `payroll-service`) built on Spring Boot 3.x and Java 17. The services interact using REST calls where necessary (such as Invoice validation querying Procurement status) and maintain separate transactional boundary contexts with in-memory H2 databases. The user interface is a single-page React console that aggregates data from all three backends dynamically, implementing optimized client-side routing, query caching, and lazy loaded view bundles.

---

## 🏗️ Architecture Overview

The system consists of **three independent Spring Boot microservices** communicating over REST, and a **Vite React TypeScript frontend** that acts as the financial dashboard.

```mermaid
graph TD
    UI[ledger-console: Live on Vercel] -->|REST| PS[procurement-service: Live on Render]
    UI -->|REST| IFS[invoice-finance-service: Live on Render]
    UI -->|REST| PAY[payroll-service: Live on Render]
    
    IFS -->|REST: Validate PO Status| PS
```

### 1. Procurement Service (`procurement-service` · Port 8081)
- **Database:** H2 (in-memory) / MySQL swap-ready.
- **Key Entity:** `PurchaseOrder` (vendorName, amount, status).
- **Core Rules:**
  - POs $\le$ $10,000 are **auto-approved** on creation.
  - POs > $10,000 are saved as `PENDING_APPROVAL` and require manual supervisor approval.
- **OpenAPI Doc:** [Live Swagger Spec ↗](https://procurement-service-vtv3.onrender.com/swagger-ui.html) (or `http://localhost:8081/swagger-ui.html` locally)

### 2. Invoice Finance Service (`invoice-finance-service` · Port 8082)
- **Database:** H2 (in-memory) / MySQL swap-ready.
- **Key Entity:** `Invoice` (purchaseOrderId, amount, dueDate, paymentStatus).
- **Core Rules:**
  - Invoices can only be raised against existing `APPROVED` Purchase Orders.
  - Integration is live via `RestTemplate` calls from `invoice-finance-service` $\rightarrow$ `procurement-service`.
- **OpenAPI Doc:** [Live Swagger Spec ↗](https://invoice-finance-service.onrender.com/swagger-ui.html) (or `http://localhost:8082/swagger-ui.html` locally)

### 3. Payroll Service (`payroll-service` · Port 8083)
- **Database:** H2 (in-memory) / MySQL swap-ready.
- **Key Entities:** `Employee` (base salary, dept) & `PayrollRun` (payslip history).
- **Core Rules:**
  - Net Pay Formula: $\text{Net} = \text{Gross} - (10\% \text{ Tax}) - \$1,500\text{ PF Deduction}$.
  - Idempotency guard: Prevent processing payroll twice for the same employee in the same month (`YYYY-MM`).
- **OpenAPI Doc:** [Live Swagger Spec ↗](https://payroll-service-epbi.onrender.com/swagger-ui.html) (or `http://localhost:8083/swagger-ui.html` locally)

### 4. Ledger Console Frontend (`ledger-console` · Port 3000 / 5173)
- **Tech Stack:** React 19, TypeScript, Tailwind CSS v4, `@tanstack/react-query`, `framer-motion`, `recharts`.
- **Design Language:** Sleek financial control room, paper-trail background, custom stamp badge animations, and strict tabular-nums alignment for monetary data.

---

## ⚡ Quick Start

### Option A: Run via Docker Compose (Recommended)
Build and spin up the entire multi-service application in a single command:
```bash
docker-compose up --build
```
- **React Frontend Console:** Access at `http://localhost:3000`
- **Procurement Service:** Access at `http://localhost:8081`
- **Invoice Service:** Access at `http://localhost:8082`
- **Payroll Service:** Access at `http://localhost:8083`

### Option B: Local Development
Ensure Java 17 and Node.js $\ge$ 20 are installed.

1. **Start the Backends (run each in a separate terminal):**
   ```bash
   # In procurement-service/
   ./mvnw spring-boot:run
   
   # In invoice-finance-service/
   ./mvnw spring-boot:run
   
   # In payroll-service/
   ./mvnw spring-boot:run
   ```
2. **Start the React Frontend:**
   ```bash
   cd ledger-console
   npm install --legacy-peer-deps
   npm run dev
   ```
   Open `http://localhost:5173` in your browser.

---

## 🧪 Running the Test Suite
Each backend microservice has 16 comprehensive unit and integration tests (totaling 48 tests):
```bash
cd procurement-service && ./mvnw test
cd ../invoice-finance-service && ./mvnw test
cd ../payroll-service && ./mvnw test
```

---

## 🧑‍💻 Interview Highlights & Design Decisions

### 1. How did you handle Service-to-Service failures?
When `invoice-finance-service` queries `procurement-service`, network outages or client errors are mapped explicitly:
- **`HttpClientErrorException.NotFound` (404):** Mapped to `BusinessRuleException` (returns `422 Unprocessable Entity`) indicating the referenced PO does not exist.
- **`ResourceAccessException` (Network Timeout/Down):** Mapped to custom `ExternalServiceException` (returns `503 Service Unavailable`), preventing cascading failures.
- **Mirror DTO Pattern:** We created a decoupled `PurchaseOrderResponse` class in `invoice-finance-service` to map payload schemas dynamically, preventing compile-time dependencies on the upstream entity.

### 2. How is Idempotency guaranteed in Payroll?
We enforced a unique index constraint at the JPA database level on `(employee_id, pay_month)` in the `payroll_runs` table, backed by an application-level existence check (`existsByEmployeeIdAndMonth`) in `PayrollService` that throws a `BusinessRuleException` (422) if a duplicate run is attempted.

### 3. How is the H2 Database swapped to MySQL in Production?
Every service's `application.yml` contains pre-configured MySQL dataSource blocks. To swap, comment out the H2 block, uncomment the MySQL block, and supply these environment variables:
- `MYSQL_USER`
- `MYSQL_PASSWORD`
- `SPRING_DATASOURCE_URL` (pointing to the MySQL server)

### 4. How did you optimize Frontend Bundle Performance?
We identified that incorporating data visualization libraries like `recharts` (and its heavy transitive `d3` dependency) into the initial javascript payload created a monolithic chunk exceeding **791 kB**, violating default bundle size thresholds. 
To resolve this:
- We implemented **route-based code splitting** via `React.lazy` and `Suspense` for the main pages.
- This successfully isolated Recharts into its own dynamic chunk (`OverviewPage.js` $\approx$ 371 kB), which only loads when a user navigates to the Overview tab.
- Consequently, the critical path initial entry chunk (`index.js`) dropped to **394 kB** (125 kB gzipped), improving initial load performance by over 50% while satisfying modern tree-shaking and lighthouse scoring criteria.

