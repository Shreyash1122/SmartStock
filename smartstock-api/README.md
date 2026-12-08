# SMARTSTOCK API

Spring Boot 3 REST API foundation backed by MongoDB.

Run a local MongoDB instance, then start the API with `mvn spring-boot:run`. The product resource is available at `http://localhost:8080/api/products`.

Product SKUs must be unique. Creating a product with an existing SKU returns `409 Conflict`.

Set `MONGODB_URI` when using MongoDB Atlas or another non-local database.
