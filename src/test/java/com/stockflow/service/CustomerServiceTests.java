package com.stockflow.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.stockflow.dto.request.CustomerRequest;
import com.stockflow.entity.Customer;
import com.stockflow.repository.CustomerRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CustomerServiceTests {
  private final CustomerRepository customers = mock(CustomerRepository.class);
  private final CustomerService service = new CustomerService(customers);

  @Test
  void createsCustomerWithGeneratedNumberAndNormalizedFields() {
    when(customers.nextCustomerNumber()).thenReturn(12L);
    when(customers.save(any(Customer.class))).thenAnswer(invocation -> invocation.getArgument(0));

    var result =
        service.create(
            new CustomerRequest(" Acme ", " Jane ", " sales@acme.test ", " 555 ", " ", null));

    assertEquals("CUS-000012", result.customerNumber());
    assertEquals("Acme", result.companyName());
    assertEquals("Jane", result.contactName());
    assertNull(result.address());
  }

  @Test
  void rejectsDuplicateCompanyNameOnUpdate() {
    Customer customer = new Customer("CUS-1", "Old", null, null, null, null);
    when(customers.findById(4L)).thenReturn(Optional.of(customer));
    when(customers.existsByCompanyNameIgnoreCaseAndIdNot("Acme", 4L)).thenReturn(true);

    assertThrows(
        IllegalArgumentException.class,
        () ->
            service.update(4L, new CustomerRequest("Acme", null, null, null, null, Boolean.TRUE)));
  }
}
