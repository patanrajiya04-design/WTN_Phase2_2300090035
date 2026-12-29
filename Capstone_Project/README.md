<p align="center"><img src="images/banner.svg" alt="Banking and Financial Management System" width="100%"></p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-17+-orange?logo=openjdk&style=flat-square" alt="Java 17+">
  <img src="https://img.shields.io/badge/Spring%20Boot-3.5-6DB33F?logo=springboot&logoColor=white&style=flat-square" alt="Spring Boot">
  <img src="https://img.shields.io/badge/Spring%20Security-JWT-6DB33F?logo=springsecurity&logoColor=white&style=flat-square" alt="JWT">
  <img src="https://img.shields.io/badge/MySQL-8+-4479A1?logo=mysql&logoColor=white&style=flat-square" alt="MySQL">
  <img src="https://img.shields.io/badge/Kafka-events-231F20?logo=apachekafka&style=flat-square" alt="Kafka">
  <img src="https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=black&style=flat-square" alt="React">
  <img src="https://img.shields.io/badge/tests-28%20passing-1d7f4d?style=flat-square" alt="28 tests">
</p>

# Banking and Financial Management System

A secure banking application built with a **React** frontend and **Spring Boot microservices**, using **JWT** security, **MySQL** and **Apache Kafka**.

> **Case study:** a customer transfers ₹5,000 from one account to another. The system validates the balance, processes the transaction and generates a reference number.

> **[Open the live demo](https://patanrajiya04-design.github.io/WTN_Phase2_230090035/)** — the frontend with made-up data, running entirely in your browser. There is no server, database or Kafka behind it; to see the real backend, follow [Run it](#4-run-it).

## Contents

[Features](#features) · [Screenshots](#screenshots) · [Architecture](#1-architecture) · [Transfer flow](#2-the-case-study-transfer-5000) · [Install](#3-install-once) · [Run](#4-run-it) · [Logins](#5-logins) · [API](#6-api-all-through-httplocalhost8080api) · [Security](#7-security) · [Tests](#8-tests) · [Limits](#9-known-limits) · [Structure](#project-structure)

## Features

| Module | What the user can do |
|---|---|
| Registration and login | Sign up as a customer, sign in with JWT |
| Accounts | Open savings or current accounts, close an empty one |
| Balance | See the live balance of each account |
| Money transfer | Send money and receive a reference number |
| Deposit and withdrawal | Add or take out money |
| Transaction history | View all entries, filtered by account |
| Beneficiaries | Add, rename and remove saved payees |
| Admin dashboard | Totals, reports, customers, freeze or unfreeze accounts |

## Screenshots

The interface follows a neoclassical style (midnight blue and gilt, Cinzel and EB Garamond type, a colonnade at sign-in). Screenshots are from a local run with demo customers.

| Sign in | My accounts |
|:--:|:--:|
| <img src="images/01-login.jpg" alt="Login page" width="420"> | <img src="images/02-accounts.jpg" alt="Accounts page with balance, deposit and withdraw" width="420"> |

| Transfer of ₹5,000 with reference number | Admin dashboard |
|:--:|:--:|
| <img src="images/03-transfer.jpg" alt="Successful transfer showing the reference number" width="420"> | <img src="images/04-admin.jpg" alt="Admin dashboard with totals and reports" width="420"> |

| Transaction history | Beneficiaries |
|:--:|:--:|
| <img src="images/05-history.jpg" alt="Transaction history table" width="420"> | <img src="images/06-beneficiaries.jpg" alt="Saved beneficiaries" width="420"> |

| Notifications | My profile |
|:--:|:--:|
| <img src="images/07-notifications.jpg" alt="Notification messages" width="420"> | <img src="images/08-profile.jpg" alt="Profile form" width="420"> |

## 1. Architecture

```mermaid
flowchart LR
    UI[React app<br/>5173] --> GW[API Gateway<br/>8080, checks JWT]
    GW --> AUTH[AuthService<br/>8081]
    GW --> CUST[CustomerService<br/>8082]
    GW --> ACC[AccountService<br/>8083]
    GW --> TXN[TransactionService<br/>8084]
    GW --> FT[FundTransferService<br/>8085]
    GW --> NOTE[NotificationService<br/>8086]
    FT --> ACC
    AUTH -. customer-events .-> K[(Kafka)]
    ACC -. bank-transactions .-> K
    K -.-> CUST
    K -.-> TXN
    K -.-> NOTE
```

All services register in Eureka (port 8761). Each has its own MySQL database.

CustomerService plays the role of the "UserService" in the common architecture.

## 2. The case study: transfer ₹5,000

```mermaid
sequenceDiagram
    actor C as Customer
    participant F as FundTransferService
    participant A as AccountService
    participant K as Kafka
    participant H as History and Notifications
    C->>F: transfer 5000 (with one-time requestId)
    F->>F: validate, create reference number
    F->>A: move money
    A->>A: lock accounts, check owner and balance
    A->>A: debit and credit in one transaction
    A-->>K: event after commit
    A-->>F: done
    F-->>C: success and reference number
    K-->>H: history lines and messages
```

Result of a real run (two new customers, ₹8,000 deposited, then the transfer):

```
POST /api/transfers          -> 201  reference TXN20261229402CF8C099, status SUCCESS
same request sent again      -> 201  same reference, no second debit
sender balance               -> 3000.00
receiver balance             -> 5000.00
transfer of 50000            -> 400  Insufficient balance
3 transfers of 2000 at once  -> one 201, two 400
```

## 3. Install once

| Tool | Version |
|---|---|
| JDK | 17 or 21 |
| Node.js | 22.12 or newer |
| MySQL Server | 8 or newer |
| Apache Kafka | 4.x |

**Mac:** `brew install mysql kafka`

**Windows:** install MySQL with the MySQL Installer. Download Kafka from <https://kafka.apache.org/downloads> and follow its KRaft quick start.

## 4. Run it

**Start MySQL and Kafka (Mac):**

```bash
mysql.server start
```

```bash
kafka-server-start /opt/homebrew/etc/kafka/server.properties
```

Keep the Kafka window open.

**Start the backend** (from `Capstone_Project/Backend`):

```bash
bash scripts/start-all.sh
```

The default MySQL login is `root` / `root`. If yours differs, for example a new Homebrew MySQL has an empty password:

```bash
DB_USER=root DB_PASSWORD= bash scripts/start-all.sh
```

On Windows, run `scripts\start-all.bat` (set `DB_PASSWORD` first if needed). The databases and tables are created automatically.

**Start the frontend** (from `Capstone_Project/Frontend`):

```bash
npm install && npm run dev
```

Open <http://localhost:5173>. Stop the backend with `bash scripts/stop-all.sh`.

## 5. Logins

| Role | Username | Password |
|---|---|---|
| Admin | `admin` | `Admin@123` |
| Customer | register on the login page | your choice |

These are practice defaults. For real use set `ADMIN_PASSWORD`, `JWT_SECRET` and `INTERNAL_KEY`.

## 6. API (all through `http://localhost:8080/api`)

| Method and path | Who | What |
|---|---|---|
| POST `/auth/register`, `/auth/login` | anyone | get a JWT |
| GET, PUT `/customers/me` | signed in | own profile |
| GET `/customers` | admin | all customers |
| GET, POST, PUT, DELETE `/beneficiaries` | customer | manage beneficiaries |
| POST, GET `/accounts` | customer | open and list accounts |
| GET `/accounts/{number}`, `/accounts/{number}/balance` | owner or admin | account details, balance |
| GET `/accounts/lookup/{number}` | signed in | holder name, to check a beneficiary |
| POST `/accounts/{number}/deposit`, `/withdraw` | owner | move cash |
| PUT `/accounts/{number}/status` | admin (owner may close an empty account) | freeze, unfreeze, close |
| GET `/accounts/admin/all`, `/accounts/admin/summary` | admin | dashboard |
| POST, GET `/transfers` | customer | send money, own transfers |
| GET `/transfers/{reference}` | owner or admin | one transfer by its reference number |
| GET `/transfers/admin/all` | admin | all transfers |
| GET `/transactions` | signed in | own history |
| GET `/transactions/admin/report` | admin | totals by type |
| GET `/notifications` | signed in | own messages |

Swagger UI for each service: `http://localhost:8081/swagger-ui.html` to `:8086`. Log in, press **Authorize** and paste the token.

## 7. Security

* Passwords are stored as BCrypt hashes.
* The JWT is checked at the gateway and again in every service.
* Public registration always creates a `CUSTOMER`.
* A customer can only read and use their own accounts.
* The money-moving internal endpoint has no gateway route and also needs an internal key.
* A repeated transfer request returns the same reference and moves no money twice.

## 8. Tests

The tests need no MySQL, Kafka or Eureka.

```bash
cd Backend && ./mvnw test
```

```bash
cd Frontend && npm test
```

23 backend tests (JUnit 5, Mockito, MockMvc) and 5 frontend tests (Vitest, including 2 for the demo mode) passed.

## 9. Known limits

* If Kafka is down at the moment of a transfer, the money still moves but the history line and notification are lost. A production system would use an outbox table.
* Services talk to each other over plain HTTP, which is fine only on one machine.
* The Windows script has not been run.

## Project structure

```
Capstone_Project/
├── Backend/
│   ├── common/                  shared security, errors, events
│   ├── eureka-server/           service discovery
│   ├── api-gateway/             single entry point
│   ├── auth-service/
│   ├── customer-service/
│   ├── account-service/
│   ├── transaction-service/
│   ├── fund-transfer-service/
│   ├── notification-service/
│   └── scripts/                 start and stop
└── Frontend/
    └── src/                     pages, components, API client
        └── demoApi.js           sample data used only by the live demo
```
