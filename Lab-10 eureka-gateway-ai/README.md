# Lab 10: Config Server, Eureka, API Gateway and an AI Q&A Service (Ollama)

This lab extends the Lab 9 microservices (Customer Service and Order Service) into a complete Spring Cloud system:

- **Config in Git**: every service's `.yml` configuration, including database credentials, lives in Git (`config-repo/`) and is served by a **Config Server**.
- **Eureka + API Gateway**: services register with a **Eureka** server, and an **API Gateway** (`spring-cloud-starter-gateway-server-webflux`) is the single entry point. Services find each other by name instead of host and port.
- **Two new services**: a **Product Service** and an **AI Q&A Service** that answers questions about customers and orders with a local **Ollama** language model.
- **AI data and answers**: the AI service uses **one database** (`ai_db`) filled from **one dataset** (`dataset/customer_orders.csv`), so it can answer questions such as *"How many orders does customer 101 have?"* and *"Who orders what?"*

## Architecture

```
                           ┌──────────────────────┐
                           │ Config Server :8888  │ ◀── reads config-repo/*.yml from Git (GitHub)
                           └──────────┬───────────┘
                                      │ every service loads its config at startup
                           ┌──────────▼───────────┐
                           │ Eureka Server :8761  │ ◀── every service registers here
                           └──────────────────────┘
Client (Postman / curl)
        │
        ▼
┌───────────────────┐  lb://customer-service  ┌────────────────────────┐
│ API Gateway :8090 │ ───────────────────────▶ │ customer-service :8081 │ ──▶ MongoDB customer_db
│ /api/customers/** │                          └────────────────────────┘
│ /api/orders/**    │  lb://order-service      ┌────────────────────────┐   RestClient (@LoadBalanced)
│ /api/products/**  │ ───────────────────────▶ │ order-service    :8082 │ ──▶ http://customer-service
│ /api/ai/**        │                          └──────────┬─────────────┘
└───────────────────┘                                     └──▶ MySQL order_db
          │            lb://product-service     ┌────────────────────────┐
          ├────────────────────────────────────▶ │ product-service  :8083 │ ──▶ MySQL product_db
          │            lb://ai-service          ┌────────────────────────┐
          └────────────────────────────────────▶ │ ai-service       :8084 │ ──▶ MySQL ai_db (dataset)
                                                 └──────────┬─────────────┘
                                                            └──▶ Ollama :11434 (qwen2.5:7b)
```

| Service | Port | Role | Data |
|---|---|---|---|
| config-server | 8888 | Serves configuration from Git (`@EnableConfigServer`) | `config-repo/` in Git |
| eureka-server | 8761 | Service registry (`@EnableEurekaServer`) | |
| api-gateway | 8090 | Single entry point, routes by path to `lb://<service>` | |
| customer-service | 8081 | Customer CRUD (from Lab 9) | MongoDB `customer_db` |
| order-service | 8082 | Order CRUD; checks customers through Eureka (from Lab 9) | MySQL `order_db` |
| product-service | 8083 | **New:** product catalog CRUD | MySQL `product_db` |
| ai-service | 8084 | **New:** AI Q&A over the order dataset with Ollama | MySQL `ai_db` |

The gateway uses port **8090** because port 8080 was already taken by another program on the development machine. Change `server.port` in `config-repo/api-gateway.yml` to use a different port.

## Tech stack

| Component | Version |
|---|---|
| Java | 21 |
| Spring Boot | 4.1.3 |
| Spring Cloud | 2025.1.5 (Config, Netflix Eureka, Gateway Server WebFlux) |
| Spring AI | 2.0.3 (`spring-ai-starter-model-ollama`) |
| Ollama | local, model `qwen2.5:7b` |
| MongoDB | 8.x or 9.x |
| MySQL | 8.4 |

## Configuration in Git (`config-repo/`)

Each service keeps only two lines locally, in `src/main/resources/application.properties`:

```properties
spring.application.name=order-service
spring.config.import=configserver:http://localhost:8888
```

At startup the service asks the Config Server for its configuration. The Config Server reads it from the Git repository (`spring.cloud.config.server.git.*` in `config-server/src/main/resources/application.properties`):

| File | Used by | Contains |
|---|---|---|
| `application.yml` | every service | Eureka server URL, error messages |
| `api-gateway.yml` | api-gateway | port 8090, the four routes |
| `customer-service.yml` | customer-service | port, MongoDB URI |
| `order-service.yml` | order-service | port, MySQL URL, username and password, `customer-service.base-url` |
| `product-service.yml` | product-service | port, MySQL URL, username and password |
| `ai-service.yml` | ai-service | port, MySQL URL, username and password, Ollama URL and model |

To check what the Config Server serves: `http://localhost:8888/order-service/default`.

To change a setting, edit the `.yml` file, commit and push it, then restart the service.

## Eureka and the API Gateway

- Every service registers with Eureka under its `spring.application.name`. Dashboard: `http://localhost:8761`.
- The gateway routes by path. `uri: lb://order-service` means: look up `order-service` in Eureka and send the request to one of its running instances.
- Order Service calls Customer Service **by name**. `RestClientConfig` defines a `@LoadBalanced RestClient.Builder`, and the base URL is `http://customer-service`, which is resolved through Eureka. A separate `@Primary` plain builder is used for everything else, such as the Eureka client's own calls to `localhost:8761`.

## The AI Q&A service

1. On first start, `DatasetLoader` reads `dataset/customer_orders.csv` (15 orders from customers 101 to 106) and stores it in the `customer_orders` table of `ai_db`.
2. For each question, `AiService` reads the rows and builds the context for the model:
   - a **customer summary** (orders and items per customer),
   - a **product summary** (who ordered each product),
   - the full list of orders.

   The counting is done in Java, so numbers like "3 orders" are exact. The model only reads and phrases them.
3. Spring AI's `ChatClient` sends the instructions, the data and the question to Ollama (`qwen2.5:7b`, temperature 0), and returns the answer.

| Method | URI | Description |
|---|---|---|
| POST | `/api/ai/ask` | Ask a question. Body: `{"question": "..."}` |
| GET | `/api/ai/ask?question=...` | The same, from a browser |
| GET | `/api/ai/dataset` | All rows of the dataset |
| GET | `/api/ai/dataset/customers/{customerId}` | The rows of one customer |

Example answers:

| Question | Answer |
|---|---|
| How many orders does customer 101 have? | Customer 101 has 3 orders. |
| What has customer 102 ordered? | Customer 102 (Sara Tadesse) has ordered Samsung 29 x1 and JBL Speaker x1. |
| Which customers ordered Samsung 29? | Customer 102 (Sara Tadesse), Customer 103 (Dawit Alemu), and Customer 106 (Meron Haile) ordered Samsung 29. |
| Who ordered JBL Speaker? | Customer 102 (Sara Tadesse) and Customer 106 (Meron Haile) ordered JBL Speaker. |
| What did customer 999 order? | I do not know. |

The first question after starting Ollama can take up to a couple of minutes while the model loads into memory; later questions take a few seconds.

## All endpoints (through the gateway, http://localhost:8090)

| Method | URI | Service |
|---|---|---|
| POST, GET | `/api/customers` | customer-service |
| GET, PUT, DELETE | `/api/customers/{id}` | customer-service |
| POST, GET | `/api/orders` | order-service |
| GET, PUT, DELETE | `/api/orders/{id}` | order-service |
| GET | `/api/orders/customer/{customerId}` | order-service |
| POST, GET | `/api/products` (GET also takes `?brand=Samsung`) | product-service |
| GET, PUT, DELETE | `/api/products/{id}` | product-service |
| POST, GET | `/api/ai/ask` | ai-service |
| GET | `/api/ai/dataset`, `/api/ai/dataset/customers/{customerId}` | ai-service |

## Prerequisites

- JDK 21
- MongoDB on `localhost:27017`
- MySQL on `localhost:3306`, user `root`, password `root`
- Ollama on `localhost:11434` with the model pulled: `ollama pull qwen2.5:7b`

The databases `customer_db`, `order_db`, `product_db` and `ai_db` are created automatically.

## Run

Start the services **in this order**, in IntelliJ or with `./mvnw spring-boot:run` in each folder:

1. `config-server` (the others need it to load their configuration)
2. `eureka-server`
3. `customer-service`, `order-service`, `product-service`, `ai-service`
4. `api-gateway`

Wait about 30 seconds after starting the services so they appear in Eureka (`http://localhost:8761`), then send requests to the gateway.

The Config Server reads `config-repo/` from GitHub, so configuration changes take effect after they are pushed. To run it from the local folder instead (for example before pushing), start it with:

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments="--spring.profiles.active=native --spring.cloud.config.server.native.search-locations=file:../config-repo/"
```

## Try it

```bash
# A customer, a product and an order, all through the gateway
curl -X POST http://localhost:8090/api/customers -H "Content-Type: application/json" \
  -d '{"name":"Abebe","email":"abebe@gmail.com"}'
curl -X POST http://localhost:8090/api/products -H "Content-Type: application/json" \
  -d '{"name":"Samsung 29","brand":"Samsung","price":32000,"stock":12}'
curl -X POST http://localhost:8090/api/orders -H "Content-Type: application/json" \
  -d '{"customerId":"<customer id>","productName":"Samsung 29","quantity":1,"price":32000}'

# Ask the AI service
curl -X POST http://localhost:8090/api/ai/ask -H "Content-Type: application/json" \
  -d '{"question":"How many orders does customer 101 have?"}'
curl -X POST http://localhost:8090/api/ai/ask -H "Content-Type: application/json" \
  -d '{"question":"Who orders what?"}'
```
