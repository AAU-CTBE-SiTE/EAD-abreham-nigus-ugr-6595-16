# Lab 9: Spring Boot Microservices (Customer Service and Order Service)

Two independent Spring Boot microservices that communicate over REST:

- **Customer Service** stores customers in **MongoDB**.
- **Order Service** stores orders in **MySQL** and calls Customer Service with Spring's **RestClient** to check that a customer exists and to show who placed an order.

Each service has its own project, port, database, controller, repository and configuration.

## Architecture

```
Postman ──▶ Customer Service :8081 ──▶ MongoDB  (customer_db, collection: customers)
                    ▲
                    │ RestClient: GET /api/customers/{id}
                    │
Postman ──▶ Order Service    :8082 ──▶ MySQL    (order_db, table: orders)
```

| | Customer Service | Order Service |
|---|---|---|
| Port | 8081 | 8082 |
| Database | MongoDB `customer_db` | MySQL `order_db` |
| Persistence | Spring Data MongoDB (`MongoRepository`) | Spring Data JPA (`JpaRepository`) |
| Stores | `id`, `name`, `email` | `id`, `customerId`, `productName`, `quantity`, `price` |
| Calls another service | No | Yes, Customer Service through RestClient |

## Tech stack

| Component | Version |
|---|---|
| Java | 21 |
| Spring Boot | 4.1.2 |
| MongoDB | Community Server 8.x |
| MySQL | 8.4 |
| Lombok | managed by Spring Boot |
| Build tool | Maven |

## Project structure

```
Lab-9 microservice/
├── customer-service/
│   └── src/main/
│       ├── java/com/craft/customerservice/
│       │   ├── CustomerServiceApplication.java
│       │   ├── model/Customer.java                 @Document(collection = "customers")
│       │   ├── repository/CustomerRepository.java  MongoRepository<Customer, String>
│       │   ├── service/CustomerService.java        CRUD, 404 when a customer is not found
│       │   └── controller/CustomerController.java  /api/customers
│       └── resources/application.properties        port 8081, spring.mongodb.uri
│
└── order-service/
    └── src/main/
        ├── java/com/craft/orderservice/
        │   ├── OrderServiceApplication.java
        │   ├── config/RestClientConfig.java         @Configuration + @Bean RestClient (base URL :8081)
        │   ├── client/CustomerClient.java           calls Customer Service with RestClient
        │   ├── model/Order.java                     @Entity, table "orders"
        │   ├── repository/OrderRepository.java      JpaRepository<Order, Long> + findByCustomerId
        │   ├── dto/CustomerDto.java                 customer JSON from Customer Service
        │   ├── dto/OrderResponse.java               one order + its customer
        │   ├── dto/CustomerOrdersResponse.java      one customer + all their orders
        │   ├── service/OrderService.java            customer validation, CRUD, responses
        │   └── controller/OrderController.java      /api/orders
        └── resources/application.properties         port 8082, MySQL, customer-service.base-url
```

## How the services communicate

`RestClientConfig` defines one `RestClient` bean with the base URL `http://localhost:8081`. Spring injects it into `CustomerClient` through constructor injection, and `OrderService` uses `CustomerClient`.

**Creating an order**

1. The client sends `POST /api/orders` with a `customerId`.
2. Order Service calls `GET http://localhost:8081/api/customers/{customerId}`.
3. Customer Service answers `200 OK` with the customer, or `404 Not Found`.
4. On `200`, Order Service saves the order in MySQL and returns `201 Created`.
5. On `404`, Order Service rejects the order with `400 Bad Request`.
6. If Customer Service is not running, Order Service returns `503 Service Unavailable`.

The communication is **synchronous**: Order Service waits for Customer Service's answer before it continues.

## The customer–order relationship

One customer can have many orders, and every order belongs to one customer. The two entities live in different databases owned by different services, so there is **no JPA relationship** between them. Each order stores only the customer's id in `customerId`; no customer data is copied into MySQL.

To show who placed an order, Order Service fetches the customer from Customer Service and combines both into a DTO (`OrderResponse` or `CustomerOrdersResponse`). The `Order` entity stays unchanged.

## Endpoints

### Customer Service (http://localhost:8081)

| Method | URI | Description | Success |
|---|---|---|---|
| POST | `/api/customers` | Create a customer | 201 |
| GET | `/api/customers` | Get all customers | 200 |
| GET | `/api/customers/{id}` | Get a customer by id (404 if missing) | 200 |
| PUT | `/api/customers/{id}` | Update a customer | 200 |
| DELETE | `/api/customers/{id}` | Delete a customer | 204 |

### Order Service (http://localhost:8082)

| Method | URI | Description | Success |
|---|---|---|---|
| POST | `/api/orders` | Create an order (customer must exist) | 201 |
| GET | `/api/orders` | Get all orders | 200 |
| GET | `/api/orders/{id}` | Get an order with its customer's details | 200 |
| PUT | `/api/orders/{id}` | Update an order | 200 |
| DELETE | `/api/orders/{id}` | Delete an order | 204 |
| GET | `/api/orders/customer/{customerId}` | Get a customer and all their orders | 200 |

## Prerequisites

- JDK 21
- MongoDB running on `localhost:27017` (no login)
- MySQL running on `localhost:3306` with user `root` / password `root` (see `order-service/src/main/resources/application.properties`)

The databases `customer_db` and `order_db` are created automatically.

## Run

Start **Customer Service first**, then Order Service. In IntelliJ, run `CustomerServiceApplication` and `OrderServiceApplication`. From the command line, in two terminals:

```bash
cd customer-service
./mvnw spring-boot:run
```

```bash
cd order-service
./mvnw spring-boot:run
```

## Test with curl

Replace `<customerId>` with the `id` returned when you create a customer.

```bash
# Create a customer
curl -X POST http://localhost:8081/api/customers \
  -H "Content-Type: application/json" \
  -d '{"name":"Abebe","email":"abebe@gmail.com"}'

# Create two orders for that customer
curl -X POST http://localhost:8082/api/orders \
  -H "Content-Type: application/json" \
  -d '{"customerId":"<customerId>","productName":"Laptop","quantity":1,"price":85000}'

curl -X POST http://localhost:8082/api/orders \
  -H "Content-Type: application/json" \
  -d '{"customerId":"<customerId>","productName":"Mouse","quantity":2,"price":1200}'

# An order with its customer
curl http://localhost:8082/api/orders/1

# A customer and all their orders
curl http://localhost:8082/api/orders/customer/<customerId>

# An order for a customer that does not exist -> 400 Bad Request
curl -X POST http://localhost:8082/api/orders \
  -H "Content-Type: application/json" \
  -d '{"customerId":"000000000000000000000000","productName":"Phone","quantity":1,"price":30000}'
```

Example response for `GET /api/orders/1`:

```json
{
  "orderId": 1,
  "productName": "Laptop",
  "quantity": 1,
  "price": 85000.0,
  "customer": {
    "id": "6650f1c2a1b2c3d4e5f60718",
    "name": "Abebe",
    "email": "abebe@gmail.com"
  }
}
```
