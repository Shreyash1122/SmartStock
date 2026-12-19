package com.smartstock.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
class ProductControllerTest {
  @Autowired private MockMvc mvc;
  @MockBean private ProductRepository products;

  @Test
  void allUsesAlphabeticalNameAndSkuSort() throws Exception {
    when(products.findAll(org.springframework.data.domain.Sort.by("name").ascending().and(org.springframework.data.domain.Sort.by("sku").ascending()))).thenReturn(List.of(
        new Product("laptop-a", "LAP-001", "Laptop", "Computers", null, 800, 1000, 5, ProductStatus.ACTIVE),
        new Product("laptop-b", "LAP-002", "Laptop", "Computers", null, 800, 1000, 5, ProductStatus.ACTIVE),
        new Product("mouse-id", "MOU-001", "Mouse", "Accessories", null, 20, 30, 5, ProductStatus.ACTIVE)));

    mvc.perform(get("/api/products"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].name").value("Laptop"))
        .andExpect(jsonPath("$[0].sku").value("LAP-001"))
        .andExpect(jsonPath("$[1].sku").value("LAP-002"))
        .andExpect(jsonPath("$[2].name").value("Mouse"));
  }

  @Test
  void byIdReturnsTheRequestedProduct() throws Exception {
    when(products.findById("product-id")).thenReturn(Optional.of(new Product("product-id", "LAP-001", "Laptop", "Computers", "Acme", 800, 1000, 5, ProductStatus.ACTIVE)));

    mvc.perform(get("/api/products/product-id"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value("product-id"))
        .andExpect(jsonPath("$.sku").value("LAP-001"));
  }

  @Test
  void byIdReturnsNotFoundForUnknownProduct() throws Exception {
    mvc.perform(get("/api/products/missing-id"))
        .andExpect(status().isNotFound());
  }

  @Test
  void createIgnoresClientSuppliedId() throws Exception {
    when(products.save(any())).thenAnswer(invocation -> {
      Product product = invocation.getArgument(0);
      return new Product("generated-id", product.sku(), product.name(), product.category(), product.brand(), product.costPrice(), product.sellingPrice(), product.reorderLevel(), product.status());
    });

    mvc.perform(post("/api/products")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"id\":\"existing-id\",\"sku\":\"LAP-001\",\"name\":\"Laptop\",\"category\":\"Computers\",\"costPrice\":800,\"sellingPrice\":1000,\"reorderLevel\":5}"))
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", "http://localhost/api/products/generated-id"));

    ArgumentCaptor<Product> saved = ArgumentCaptor.forClass(Product.class);
    Mockito.verify(products).save(saved.capture());
    assertThat(saved.getValue().id()).isNull();
  }

  @Test
  void createRejectsDuplicateSku() throws Exception {
    when(products.findBySku("LAP-001")).thenReturn(Optional.of(new Product("existing-id", "LAP-001", "Laptop", "Computers", null, 800, 1000, 5, ProductStatus.ACTIVE)));

    mvc.perform(post("/api/products")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"sku\":\"LAP-001\",\"name\":\"Laptop\",\"category\":\"Computers\",\"costPrice\":800,\"sellingPrice\":1000,\"reorderLevel\":5}"))
        .andExpect(status().isConflict());

    Mockito.verify(products, Mockito.never()).save(any());
  }

  @Test
  void createReturnsConflictWhenSkuIsAddedConcurrently() throws Exception {
    when(products.save(any())).thenThrow(new DuplicateKeyException("duplicate SKU"));

    mvc.perform(post("/api/products")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"sku\":\"LAP-001\",\"name\":\"Laptop\",\"category\":\"Computers\",\"costPrice\":800,\"sellingPrice\":1000,\"reorderLevel\":5}"))
        .andExpect(status().isConflict());
  }

  @Test
  void updateRejectsSkuUsedByAnotherProduct() throws Exception {
    when(products.existsById("product-id")).thenReturn(true);
    when(products.findBySku("LAP-001")).thenReturn(Optional.of(new Product("other-id", "LAP-001", "Laptop", "Computers", null, 800, 1000, 5, ProductStatus.ACTIVE)));

    mvc.perform(put("/api/products/product-id")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"sku\":\"LAP-001\",\"name\":\"Laptop\",\"category\":\"Computers\",\"costPrice\":800,\"sellingPrice\":1000,\"reorderLevel\":5}"))
        .andExpect(status().isConflict());

    Mockito.verify(products, Mockito.never()).save(any());
  }

  @Test
  void updateReturnsConflictWhenSkuIsAddedConcurrently() throws Exception {
    when(products.existsById("product-id")).thenReturn(true);
    when(products.save(any())).thenThrow(new DuplicateKeyException("duplicate SKU"));

    mvc.perform(put("/api/products/product-id")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"sku\":\"LAP-001\",\"name\":\"Laptop\",\"category\":\"Computers\",\"costPrice\":800,\"sellingPrice\":1000,\"reorderLevel\":5}"))
        .andExpect(status().isConflict());
  }

  @Test
  void deleteRemovesExistingProduct() throws Exception {
    when(products.existsById("product-id")).thenReturn(true);

    mvc.perform(delete("/api/products/product-id"))
        .andExpect(status().isNoContent());

    Mockito.verify(products).deleteById("product-id");
  }

  @Test
  void deleteReturnsNotFoundForUnknownProduct() throws Exception {
    mvc.perform(delete("/api/products/missing-id"))
        .andExpect(status().isNotFound());

    Mockito.verify(products, Mockito.never()).deleteById(any());
  }

  @Test
  void deleteReturnsNotFoundWhenProductIsRemovedConcurrently() throws Exception {
    when(products.existsById("product-id")).thenReturn(true);
    Mockito.doThrow(new EmptyResultDataAccessException(1)).when(products).deleteById("product-id");

    mvc.perform(delete("/api/products/product-id"))
        .andExpect(status().isNotFound());
  }
}
