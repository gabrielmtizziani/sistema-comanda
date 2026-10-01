package com.goup.comandas.customer.service;

import com.goup.comandas.customer.dto.CustomerDto;
import com.goup.comandas.customer.entity.Customer;
import com.goup.comandas.customer.repository.CustomerRepository;
import com.goup.comandas.shared.exception.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

@Service
public class CustomerService {
    private final CustomerRepository repository;
    public CustomerService(CustomerRepository repository) { this.repository = repository; }

    @Transactional(readOnly = true)
    public List<CustomerDto.Response> list(UUID tenantId) {
        return repository.findAllByTenantIdOrderByNameAsc(tenantId).stream().map(CustomerDto.Response::from).toList();
    }
    @Transactional(readOnly = true)
    public CustomerDto.Response get(UUID tenantId, UUID id) { return CustomerDto.Response.from(require(tenantId, id)); }

    @Transactional
    public CustomerDto.Response create(UUID tenantId, CustomerDto.Request request) {
        checkName(tenantId, request.name(), null);
        Customer customer = new Customer(tenantId);
        customer.update(request.name(), request.phone(), request.cpf(), request.notes());
        return CustomerDto.Response.from(repository.saveAndFlush(customer));
    }
    @Transactional
    public CustomerDto.Response update(UUID tenantId, UUID id, CustomerDto.Request request) {
        Customer customer = require(tenantId, id);
        checkName(tenantId, request.name(), id);
        customer.update(request.name(), request.phone(), request.cpf(), request.notes());
        return CustomerDto.Response.from(repository.saveAndFlush(customer));
    }
    @Transactional
    public CustomerDto.Response status(UUID tenantId, UUID id, boolean active) {
        Customer customer = require(tenantId, id);
        customer.setActive(active);
        return CustomerDto.Response.from(repository.saveAndFlush(customer));
    }
    public Customer require(UUID tenantId, UUID id) {
        return repository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "CUSTOMER_NOT_FOUND", "Cliente não encontrado."));
    }

    private void checkName(UUID tenantId, String name, UUID id) {
        String normalizedName = name.trim();
        boolean exists = id == null ? repository.existsByTenantIdAndNameIgnoreCase(tenantId, normalizedName)
                : repository.existsByTenantIdAndNameIgnoreCaseAndIdNot(tenantId, normalizedName, id);
        if (exists) throw new BusinessException(HttpStatus.CONFLICT, "CUSTOMER_NAME_EXISTS", "Já existe um cliente com esse nome.");
    }
}
