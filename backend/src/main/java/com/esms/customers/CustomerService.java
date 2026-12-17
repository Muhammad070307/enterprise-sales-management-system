package com.esms.customers;

import com.esms.common.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    public CustomerResponse createCustomer(CustomerRequest request) {
        String email = normalizeEmail(request.email());

        if (email != null && customerRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException(
                    "A customer with this email address already exists."
            );
        }

        Customer customer = new Customer();
        applyRequest(customer, request, email);
        customer.setActive(request.active() == null || request.active());

        return toResponse(customerRepository.save(customer));
    }

    @Transactional(readOnly = true)
    public List<CustomerResponse> getAllCustomers(String search) {
        List<Customer> customers;

        if (search == null || search.isBlank()) {
            customers = customerRepository.findAll();
        } else {
            String term = search.trim();

            customers = customerRepository
                    .findByFullNameContainingIgnoreCaseOrCompanyNameContainingIgnoreCaseOrEmailContainingIgnoreCaseOrPhoneContainingIgnoreCase(
                            term, term, term, term
                    );
        }

        return customers.stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CustomerResponse getCustomerById(Long id) {
        return toResponse(findCustomer(id));
    }

    public CustomerResponse updateCustomer(Long id, CustomerRequest request) {
        Customer customer = findCustomer(id);
        String email = normalizeEmail(request.email());

        if (email != null
                && customerRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new IllegalArgumentException(
                    "Another customer already uses this email address."
            );
        }

        applyRequest(customer, request, email);

        if (request.active() != null) {
            customer.setActive(request.active());
        }

        return toResponse(customerRepository.save(customer));
    }

    public void deleteCustomer(Long id) {
        Customer customer = findCustomer(id);
        customerRepository.delete(customer);
    }

    private Customer findCustomer(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer not found with ID: " + id
                ));
    }

    private void applyRequest(
            Customer customer,
            CustomerRequest request,
            String email
    ) {
        customer.setFullName(request.fullName().trim());
        customer.setCompanyName(clean(request.companyName()));
        customer.setEmail(email);
        customer.setPhone(clean(request.phone()));
        customer.setAddress(clean(request.address()));
        customer.setNotes(clean(request.notes()));
    }

    private String normalizeEmail(String email) {
        String cleaned = clean(email);
        return cleaned == null ? null : cleaned.toLowerCase();
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private CustomerResponse toResponse(Customer customer) {
        return new CustomerResponse(
                customer.getId(),
                customer.getFullName(),
                customer.getCompanyName(),
                customer.getEmail(),
                customer.getPhone(),
                customer.getAddress(),
                customer.getNotes(),
                customer.isActive(),
                customer.getCreatedAt(),
                customer.getUpdatedAt()
        );
    }
}