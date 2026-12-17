package com.esms.customers;

import com.esms.common.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('customers.create')")
    public ApiResponse<CustomerResponse> createCustomer(
            @Valid @RequestBody CustomerRequest request
    ) {
        return ApiResponse.success(
                "Customer created successfully.",
                customerService.createCustomer(request)
        );
    }

    @GetMapping
    @PreAuthorize("hasAuthority('customers.view')")
    public ApiResponse<List<CustomerResponse>> getAllCustomers(
            @RequestParam(required = false) String search
    ) {
        return ApiResponse.success(
                "Customers retrieved successfully.",
                customerService.getAllCustomers(search)
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('customers.view')")
    public ApiResponse<CustomerResponse> getCustomerById(
            @PathVariable Long id
    ) {
        return ApiResponse.success(
                "Customer retrieved successfully.",
                customerService.getCustomerById(id)
        );
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('customers.update')")
    public ApiResponse<CustomerResponse> updateCustomer(
            @PathVariable Long id,
            @Valid @RequestBody CustomerRequest request
    ) {
        return ApiResponse.success(
                "Customer updated successfully.",
                customerService.updateCustomer(id, request)
        );
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('customers.delete')")
    public ApiResponse<Void> deleteCustomer(@PathVariable Long id) {
        customerService.deleteCustomer(id);
        return ApiResponse.success("Customer deleted successfully.", null);
    }
}