# SMARTSTOCK API

Spring Boot 3 REST API foundation backed by MongoDB.

Run a local MongoDB instance, then start the API with `mvn spring-boot:run`. The product resource is available at `http://localhost:8080/api/products`.

Product SKUs must be unique. Creating or updating a product with another product's SKU returns `409 Conflict`, including a duplicate created concurrently after the API validation check. Product listings sort alphabetically by name, then by SKU when names match.

Delete a product with `DELETE /api/products/{id}`. The API returns `204 No Content` on success and `404 Not Found` when the product does not exist, including when it is removed concurrently.

Set `MONGODB_URI` when using MongoDB Atlas or another non-local database.
