package com.stockflow.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import com.stockflow.dto.request.SupplierRequest;
import com.stockflow.repository.SupplierRepository;
import org.junit.jupiter.api.Test;

class SupplierServiceTests {
  private final SupplierRepository suppliers = mock(SupplierRepository.class);
  private final SupplierService service = new SupplierService(suppliers);

  @Test
  void rejectsDuplicateSupplierNames() {
    when(suppliers.existsByCompanyNameIgnoreCase("Acme")).thenReturn(true);

    assertThrows(
        IllegalArgumentException.class,
        () -> service.create(new SupplierRequest(" Acme ", null, null, null, null, null)));

    verify(suppliers, never()).save(any());
  }
}
