package com.stockflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.stockflow.entity.Product;
import com.stockflow.repository.CategoryRepository;
import com.stockflow.repository.ProductRepository;
import com.stockflow.repository.StockLevelRepository;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

class ProductServiceTests {

  private final ProductRepository products = mock(ProductRepository.class);
  private final StockLevelRepository levels = mock(StockLevelRepository.class);
  private final ProductService service =
      new ProductService(products, mock(CategoryRepository.class), levels);

  @Test
  void loadsPageStockTotalsWithOneBatchQuery() {
    Product first = product(1L, "SKU-1", "First");
    Product second = product(2L, "SKU-2", "Second");
    when(products.findAll(org.mockito.ArgumentMatchers.any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(first, second)));
    when(levels.totalsForProducts(anyCollection()))
        .thenReturn(List.<Object[]>of(new Object[] {1L, new BigDecimal("7")}));

    var result = service.products(null, 0, 20);

    assertThat(result.getContent())
        .extracting("quantity")
        .containsExactly(new BigDecimal("7"), BigDecimal.ZERO);
    verify(levels).totalsForProducts(List.of(1L, 2L));
    verify(levels, never()).totalForProduct(org.mockito.ArgumentMatchers.anyLong());
  }

  private Product product(Long id, String sku, String name) {
    Product product =
        new Product(sku, name, null, null, "EA", BigDecimal.ONE, BigDecimal.ZERO);
    ReflectionTestUtils.setField(product, "id", id);
    return product;
  }
}
