package com.smartstock.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
class ProductControllerTest {
  @Autowired private MockMvc mvc;
  @MockBean private ProductRepository products;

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
}
