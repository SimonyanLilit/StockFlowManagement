package com.stockflow.service;

import com.stockflow.dto.request.CustomerRequest;
import com.stockflow.dto.response.CustomerResponse;
import com.stockflow.entity.Customer;
import com.stockflow.exception.ConflictException;
import com.stockflow.exception.ErrorCode;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.repository.CustomerRepository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Owns customer lifecycle and customer lookup operations.
 */
@Service
public class CustomerService {
    private final CustomerRepository customers;

    public CustomerService(CustomerRepository customers) {
        this.customers = customers;
    }

    /**
     * Returns a filtered, paginated customer list.
     *
     * @param query optional text used to filter the results
     * @param page  zero-based page index
     * @param size  maximum number of records requested per page
     * @return result produced by the operation
     */
    @Transactional(readOnly = true)
    public Page<CustomerResponse> customers(String query, int page, int size) {
        return customers
                .search(
                        query == null ? "" : query.trim(),
                        PageRequest.of(
                                Math.max(0, page), Math.min(Math.max(size, 1), 100), Sort.by("companyName")))
                .map(CustomerResponse::from);
    }

    /**
     * Returns active customers for order entry.
     *
     * @return result produced by the operation
     */
    @Transactional(readOnly = true)
    public List<CustomerResponse> activeCustomers() {
        return customers.findByActiveTrueOrderByCompanyNameAsc().stream()
                .map(CustomerResponse::from)
                .toList();
    }

    /**
     * Creates a customer after enforcing company-name uniqueness.
     *
     * @param request validated request payload
     * @return result produced by the operation
     */
    @Transactional
    public CustomerResponse create(CustomerRequest request) {
        String name = request.companyName().trim();
        if (customers.existsByCompanyNameIgnoreCase(name)) {
            throw new ConflictException(ErrorCode.CUSTOMER_ALREADY_EXISTS, "Customer already exists");
        }
        Customer customer =
                new Customer(
                        "CUS-%06d".formatted(customers.nextCustomerNumber()),
                        name,
                        clean(request.contactName()),
                        clean(request.email()),
                        clean(request.phone()),
                        clean(request.address()));
        return CustomerResponse.from(customers.save(customer));
    }

    /**
     * Updates a customer after enforcing company-name uniqueness.
     *
     * @param id      identifier of the requested record
     * @param request validated request payload
     * @return result produced by the operation
     */
    @Transactional
    public CustomerResponse update(Long id, CustomerRequest request) {
        Customer customer = require(id);
        String name = request.companyName().trim();
        if (customers.existsByCompanyNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException(ErrorCode.CUSTOMER_ALREADY_EXISTS, "Customer already exists");
        }
        customer.update(
                name,
                clean(request.contactName()),
                clean(request.email()),
                clean(request.phone()),
                clean(request.address()),
                request.active() == null || request.active());
        return CustomerResponse.from(customer);
    }

    private Customer require(Long id) {
        return customers
                .findById(id)
                .orElseThrow(
                        () ->
                                new ResourceNotFoundException(ErrorCode.CUSTOMER_NOT_FOUND, "Customer not found"));
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
