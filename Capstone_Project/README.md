# Banking and Financial Management System

A secure banking application: customers manage accounts, deposit, withdraw, transfer money, keep beneficiaries, and see their history and notifications. An admin sees a dashboard and reports.

**React** frontend, **Spring Boot microservices**, **JWT** security, **MySQL**, **Apache Kafka**.

## 1. Architecture

```
React (5173) ──► API Gateway (8080, checks the JWT)
                    ├── AuthService          8081   register, login, JWT
                    ├── CustomerService      8082   profiles, beneficiaries
                    ├── AccountService       8083   accounts, balance, deposit, withdraw
                    ├── TransactionService   8084   history and reports
                    ├── FundTransferService  8085   transfers and reference numbers
                    └── NotificationService  8086   messages to customers
All services register in Eureka (8761). Each has its own MySQL database.

Kafka:  AuthService    ── customer-events ──►   CustomerService, NotificationService
        AccountService ── bank-transactions ──► TransactionService, NotificationService
```

CustomerService plays the role of the "UserService" in the common architecture.

## 2. The case study: transfer ₹5,000

1. The browser sends `POST /api/transfers` with a one-time `requestId`.
2. FundTransferService validates it and creates the reference number (`TXN` + date + 10 characters).
3. It asks AccountService to move the money. AccountService locks both accounts, checks the owner, status and balance, then debits and credits in **one database transaction**.
4. After the commit, a Kafka event is published.
5. TransactionService writes one history line for each account. NotificationService tells both customers.
6. The screen shows the reference number.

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
| GET `/accounts/{number}/balance` | owner or admin | balance |
| POST `/accounts/{number}/deposit`, `/withdraw` | owner | move cash |
| PUT `/accounts/{number}/status` | admin (owner may close an empty account) | freeze, unfreeze, close |
| GET `/accounts/admin/all`, `/accounts/admin/summary` | admin | dashboard |
| POST, GET `/transfers` | customer | send money, own transfers |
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

23 backend tests (JUnit 5, Mockito, MockMvc) and 3 frontend tests (Vitest) passed.

## 9. Known limits

* If Kafka is down at the moment of a transfer, the money still moves but the history line and notification are lost. A production system would use an outbox table.
* Services talk to each other over plain HTTP, which is fine only on one machine.
* The Windows script has not been run.
