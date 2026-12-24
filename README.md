# Personal Finance Manager

A web application for tracking income, expenses and savings goals. It has a REST API built with
Spring Boot and a web interface that uses it: an overview with charts, transactions, goals, reports
and categories.

**Stack:** Java 17, Spring Boot 3.5, Spring Security, Spring Data JPA, H2, JUnit 5, Mockito, Maven.
The front end is plain HTML, CSS and JavaScript with no build step. It uses the Hanken Grotesk font,
included under the SIL Open Font License.

## Setup

You need JDK 17 or newer. Maven is downloaded by the included wrapper.

```bash
./mvnw spring-boot:run
```

Open http://localhost:8080 for the web page. The API is at http://localhost:8080/api.

If macOS says it cannot find Java and you installed it with Homebrew, run this first:

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@17
```

### Configuration

Settings are in `src/main/resources/application.properties` and can be changed with environment variables.

| Variable | Default | Purpose |
|---|---|---|
| `PORT` | `8080` | HTTP port |
| `DB_URL` | `jdbc:h2:file:./data/finance` | Database location |
| `DB_USERNAME`, `DB_PASSWORD` | `sa`, empty | Database login |
| `COOKIE_SECURE` | `false` | Set to `true` when served over HTTPS |

## Tests

```bash
./mvnw verify
```

This runs the unit tests (services with Mockito) and the integration tests (full requests against an
in-memory database). The build fails if line coverage is below 80%. The coverage report is written to
`target/site/jacoco/index.html`.

To run the provided end-to-end script against a running server:

```bash
bash financial_manager_tests.sh http://localhost:8080/api
```

The script contains fixed dates. It expects 2026-12-31 to be in the future, and later 2027-01-01 too,
so some of its checks fail once those dates arrive.

## API

Requests and responses are JSON. Every endpoint except register and login needs the session cookie
that login returns.

| Method | Path | Description | Success |
|---|---|---|---|
| POST | `/api/auth/register` | Create an account | 201 |
| POST | `/api/auth/login` | Log in and receive the session cookie | 200 |
| POST | `/api/auth/logout` | End the session | 200 |
| POST | `/api/transactions` | Add a transaction | 201 |
| GET | `/api/transactions` | List transactions, newest first | 200 |
| PUT | `/api/transactions/{id}` | Change amount, category or description | 200 |
| DELETE | `/api/transactions/{id}` | Delete a transaction | 200 |
| GET | `/api/categories` | List default and custom categories | 200 |
| POST | `/api/categories` | Add a custom category | 201 |
| DELETE | `/api/categories/{name}` | Delete an unused custom category | 200 |
| POST | `/api/goals` | Add a savings goal | 201 |
| GET | `/api/goals`, `/api/goals/{id}` | Show goals with their progress | 200 |
| PUT | `/api/goals/{id}` | Change target amount or target date | 200 |
| DELETE | `/api/goals/{id}` | Delete a goal | 200 |
| GET | `/api/reports/monthly/{year}/{month}` | Totals by category for a month | 200 |
| GET | `/api/reports/yearly/{year}` | Totals by category for a year | 200 |

`GET /api/transactions` accepts these optional filters, in any combination: `startDate`, `endDate`,
`categoryId`, `category` (name) and `type` (`INCOME` or `EXPENSE`).

### Example

```bash
API=http://localhost:8080/api

curl -X POST $API/auth/register -H 'Content-Type: application/json' \
  -d '{"username":"user@example.com","password":"password123","fullName":"John Doe","phoneNumber":"+1234567890"}'

curl -c cookies.txt -X POST $API/auth/login -H 'Content-Type: application/json' \
  -d '{"username":"user@example.com","password":"password123"}'

curl -b cookies.txt -X POST $API/transactions -H 'Content-Type: application/json' \
  -d '{"amount":50000.00,"date":"2024-01-15","category":"Salary","description":"January Salary"}'
# {"id":1,"amount":50000.00,"date":"2024-01-15","category":"Salary","description":"January Salary","type":"INCOME"}

curl -b cookies.txt $API/reports/monthly/2024/1
# {"month":1,"year":2024,"totalIncome":{"Salary":50000.00},"totalExpenses":{},"netSavings":50000.00}
```

### Errors

Every error has the same shape:

```json
{ "status": 400, "error": "Bad Request", "message": "Amount must be greater than zero" }
```

| Status | Meaning |
|---|---|
| 400 | Invalid input, or deleting a category that is in use |
| 401 | Not logged in, session expired, or wrong credentials |
| 403 | The data belongs to another user, or the category is a default one |
| 404 | Not found |
| 409 | Email already registered, or category name already exists |

## Project structure

```
src/main/java/com/financemanager
├── controller   HTTP endpoints
├── service      Business rules
├── repository   Database queries
├── entity       Database tables
├── dto          Request and response objects
├── exception    ApiException and the global exception handler
└── config       Security, clock and default categories
src/main/resources/static   Web page
```

## Design decisions

- **Type comes from the category.** A transaction does not store INCOME or EXPENSE itself, so the two can never disagree.
- **Goal progress is calculated on every read.** Nothing is stored, so editing or deleting a transaction is reflected immediately in goals and reports.
- **Goals past 100%.** The percentage keeps counting above 100, while the remaining amount stops at 0.
- **Category names ignore case** and cannot repeat a default name. They cannot contain characters like `/` because the name is part of the delete URL.
- **`isCustom` and `custom`.** The specification uses `isCustom` but the test script reads `custom`, so category responses contain both. They also include `id`, which the `categoryId` filter needs.
- **Dates use UTC.** "Today" is the same wherever the server runs.
- **Security.** Passwords are hashed with BCrypt. The session cookie is HttpOnly and SameSite=Lax, and Secure when `COOKIE_SECURE=true`. CSRF tokens are not used because that cookie is not sent with cross-site POST, PUT or DELETE requests.
- **H2** keeps setup to a single command.

## Deploying to Render

1. Push this repository to GitHub.
2. In Render, choose **New > Blueprint** and select the repository. `render.yaml` and the `Dockerfile` contain the settings.
3. When the deploy finishes, run `bash financial_manager_tests.sh https://<your-app>.onrender.com/api`.

Render's free plan has no permanent disk and stops idle services. The first request after a pause is
slow, and the H2 data is cleared on every restart or deploy.
