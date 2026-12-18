package com.smartstock.product;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/products")
@CrossOrigin(origins = "http://localhost:5173")
public class ProductController {
  private final ProductRepository products;
  public ProductController(ProductRepository products) { this.products = products; }
  @GetMapping public List<Product> all() { return products.findAll(Sort.by("name").ascending().and(Sort.by("sku").ascending())); }
  @GetMapping("/{id}") public ResponseEntity<Product> byId(@PathVariable String id) { return products.findById(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build()); }
  @PostMapping public ResponseEntity<Product> create(@Valid @RequestBody Product product) {
    if (products.findBySku(product.sku()).isPresent()) return ResponseEntity.status(409).build();
    Product saved;
    try {
      saved = products.save(new Product(null, product.sku(), product.name(), product.category(), product.brand(), product.costPrice(), product.sellingPrice(), product.reorderLevel(), product.status()));
    } catch (DuplicateKeyException exception) {
      return ResponseEntity.status(409).build();
    }
    URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(saved.id()).toUri();
    return ResponseEntity.created(location).body(saved);
  }
  @PutMapping("/{id}") public ResponseEntity<Product> update(@PathVariable String id, @Valid @RequestBody Product product) {
    if (!products.existsById(id)) return ResponseEntity.notFound().build();
    if (products.findBySku(product.sku()).filter(existing -> !id.equals(existing.id())).isPresent()) return ResponseEntity.status(409).build();
    try {
      return ResponseEntity.ok(products.save(new Product(id, product.sku(), product.name(), product.category(), product.brand(), product.costPrice(), product.sellingPrice(), product.reorderLevel(), product.status())));
    } catch (DuplicateKeyException exception) {
      return ResponseEntity.status(409).build();
    }
  }
  @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable String id) {
    if (!products.existsById(id)) return ResponseEntity.notFound().build();
    try {
      products.deleteById(id);
    } catch (EmptyResultDataAccessException exception) {
      return ResponseEntity.notFound().build();
    }
    return ResponseEntity.noContent().build();
  }
}
