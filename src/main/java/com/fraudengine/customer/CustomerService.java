package com.fraudengine.customer;

import com.fraudengine.audit.AuditService;
import com.fraudengine.common.exception.ResourceNotFoundException;
import com.fraudengine.customer.dto.CustomerRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public Page<Customer> list(Pageable pageable) {
        return customerRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Customer get(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", id));
    }

    @Transactional
    public Customer create(CustomerRequest request) {
        if (customerRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException("Email already exists: " + request.email());
        }
        Customer customer = new Customer();
        customer.setFullName(request.fullName());
        customer.setEmail(request.email());
        customer.setCountry(request.country());
        if (request.status() != null) {
            customer.setStatus(request.status());
        }
        if (request.riskTier() != null) {
            customer.setRiskTier(request.riskTier());
        }
        Customer saved = customerRepository.save(customer);
        auditService.log("CUSTOMER_CREATED", "Customer", saved.getId().toString(), "email=" + saved.getEmail());
        return saved;
    }

    @Transactional
    public Customer update(Long id, CustomerRequest request) {
        Customer customer = get(id);
        customer.setFullName(request.fullName());
        customer.setEmail(request.email());
        customer.setCountry(request.country());
        if (request.status() != null) {
            customer.setStatus(request.status());
        }
        if (request.riskTier() != null) {
            customer.setRiskTier(request.riskTier());
        }
        auditService.log("CUSTOMER_UPDATED", "Customer", id.toString(), null);
        return customer;
    }

    @Transactional
    public void delete(Long id) {
        Customer customer = get(id);
        customerRepository.delete(customer);
        auditService.log("CUSTOMER_DELETED", "Customer", id.toString(), null);
    }
}
