# Electricity price alerts

Software architecture course project by **Geethika Jayasekara** and **Yasas Wijethunga**.

Electricity spot prices in Finland change every 15 minutes. You set a price limit and get a
Discord message when the price crosses it, plus a note about the cheapest coming period.

## Architecture: event-driven

```
porssisahko.net
      |
      v
price-service ---> topic.<ns>.prices ---+---> alert-service <---> MariaDB
                                        |          |
                                        |          v
                                        |     topic.<ns>.alerts
                                        |          |
                                        +---> notification-service ---> Discord
```

| Application | Port | Job | Consumes | Publishes | Owner |
|---|---|---|---|---|---|
| price-service | 8081 | Fetches prices | nothing | PricesPublished | Geethika |
| alert-service | 8082 | Stores limits and prices, detects crossings | PricesPublished | PriceLimitCrossed | Yasas |
| notification-service | 8083 | Sends Discord messages | PricesPublished, PriceLimitCrossed | nothing | Geethika |

### Why this is event-driven

- Applications never call each other. They communicate only through events on Artemis topics.
- Publishers do not know who listens. `PricesPublished` has two independent subscribers.
- Subscriptions are durable: events wait in the broker while a subscriber is off.
- Only alert-service touches the database.

The only REST API is the user's way to manage limits. It is not used between applications.

### Trade-offs to explain

- Alerts are eventually consistent: they arrive shortly after the price changes, not instantly.
- An event can be delivered again after a failure, so an alert could appear twice.
- The broker is a single point of failure.
- A durable subscription stores events only after the service has subscribed once.

## Technology

Java 21, Spring Boot 3.4.1, Maven, Apache Artemis and MariaDB on the course server,
porssisahko.net API, Discord webhook.

## Repository layout

```
contracts/              event schemas, shared
price-service/
alert-service/
notification-service/
requests.http           ready-made requests for testing
```

## Running the system

### 1. Requirements

- eduVPN connected
- Java 21 and Maven
- A MariaDB database and user on the course server
- A Discord webhook address

### 2. Environment variables

Create a file `.env` in the repository root. It is ignored by git. Fill in your own values,
with single quotes around them.

```bash
APP_NAMESPACE='demo'
ARTEMIS_URL='tcp://<course-server>:61616'
ARTEMIS_PRODUCER_USER='multicast-producer'
ARTEMIS_PRODUCER_PASSWORD='<from course instructions>'
ARTEMIS_CONSUMER_USER='multicast-consumer'
ARTEMIS_CONSUMER_PASSWORD='<from course instructions>'
DB_URL='jdbc:mariadb://<course-server>:3306/<database>'
DB_USER='<database user>'
DB_PASSWORD='<database password>'
DISCORD_WEBHOOK_URL='<webhook address>'
```

Spring Boot does not read `.env` by itself. In each terminal, load it first.
(In IntelliJ, add the same variables to the run configuration instead.)

### 3. Start order

Three terminals, from the repository root. Start the subscribers first.

```bash
set -a && source .env && set +a && cd alert-service && mvn spring-boot:run
```

```bash
set -a && source .env && set +a && cd notification-service && mvn spring-boot:run
```

```bash
set -a && source .env && set +a && cd price-service && mvn spring-boot:run
```

### 4. Use it

```bash
curl localhost:8082/prices/current
```

```bash
curl -X POST localhost:8082/limits -H 'Content-Type: application/json' -d '{"direction":"BELOW","limit":100}'
```

```bash
curl localhost:8082/limits
```

```bash
curl -X DELETE localhost:8082/limits/1
```

### 5. Test with requests.http

[requests.http](requests.http) contains the same requests ready to run, without typing curl
commands. Open it in IntelliJ IDEA and click the green run icon next to a request.
(In VS Code, use the REST Client extension.)

With all three services running, run them in order:

| Request | What it does | Expected result |
|---|---|---|
| 1. `GET /prices/current` | Checks that prices reached the database | 200 with the current price |
| 2. `POST /limits` | Adds a BELOW 1000 limit, which is crossed at once | 201, and an alert appears in Discord |
| 3. `GET /limits` | Lists the limits | 200 with the new limit and its id |
| 4. `DELETE /limits/1` | Deletes a limit. Change `1` to the id from step 3 | 204 |

## Demo

1. Start all three. The cheapest-period message appears in Discord.
2. Show the current price, then add a limit that it already crosses. The alert arrives.
3. Stop notification-service.
4. Delete the limit and add it again.
5. In the Artemis console, show the message waiting in the subscription queue.
6. Start notification-service. The waiting alert arrives.

## Troubleshooting

| Symptom | Likely cause |
|---|---|
| Connection timeout | eduVPN is off, or WSL is not using it |
| `Could not resolve placeholder` | `.env` was not loaded in that terminal |
| Client id already in use | The same application runs twice with one namespace, or two listeners share a factory |
| No events arrive | Different `APP_NAMESPACE` values, or the subscriber never started before publishing |
| Message conversion error | `_type` mapping or schema differs from CONTRACT.md |
| `Port already in use` | An earlier copy is still running |
| Database access denied | Wrong user, password or database name |
| SQL syntax error near `limit` | A column is called `limit`; use `price_limit` |

## Grading

| Requirement | Points | Covered by |
|---|---|---|
| Architecture followed | 30 | Events only between applications, fan-out, data owned by one service |
| At least two separate applications | 20 | Three applications |
| Data storage not on own computer | 20 | MariaDB on the course server |
| Asynchronous handling | 20 | Topics, durable subscriptions, scheduled jobs |
| Outside service | 10 | porssisahko.net and Discord |
