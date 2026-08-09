package com.stockflow.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import com.stockflow.dto.request.CategoryRequest;
import com.stockflow.repository.CategoryRepository;
import org.junit.jupiter.api.Test;

class CategoryServiceTests {
  private final CategoryRepository categories = mock(CategoryRepository.class);
  private final CategoryService service = new CategoryService(categories);

  @Test
  void rejectsDuplicateCategoryNames() {
    when(categories.existsByNameIgnoreCase("Hardware")).thenReturn(true);

    assertThrows(
        IllegalArgumentException.class,
        () -> service.create(new CategoryRequest("Hardware", null)));

    verify(categories, never()).save(any());
  }
}
