# Mini E-commerce Backend

Spring Boot microservices: **Auth**, **Product**, **Order**, **Payment**, with **Eureka** discovery, **Spring Cloud Gateway**, OpenFeign inter-service calls, JWT security, MySQL (one database per service), and optional Docker Compose.

Full build instructions, API tables, sample payloads, Postman import, and troubleshooting are in **[SETUP.md](SETUP.md)**.

```bash
mvn clean package -DskipTests
```

Run order: MySQL → Eureka → domain services → Gateway (see SETUP.md for ports and commands).
