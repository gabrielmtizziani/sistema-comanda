package com.goup.comandas.table.service;

import com.goup.comandas.shared.exception.BusinessException;
import com.goup.comandas.table.dto.RestaurantTableDto;
import com.goup.comandas.table.entity.RestaurantTable;
import com.goup.comandas.table.entity.TableStatus;
import com.goup.comandas.table.repository.RestaurantTableRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

@Service
public class RestaurantTableService {
    private final RestaurantTableRepository repository;
    public RestaurantTableService(RestaurantTableRepository repository) { this.repository = repository; }

    @Transactional(readOnly = true)
    public List<RestaurantTableDto.Response> list(UUID tenantId) {
        return repository.findAllByTenantIdOrderByNumberAsc(tenantId).stream().map(RestaurantTableDto.Response::from).toList();
    }
    @Transactional(readOnly = true)
    public RestaurantTableDto.Response get(UUID tenantId, UUID id) { return RestaurantTableDto.Response.from(require(tenantId, id)); }

    @Transactional
    public RestaurantTableDto.Response create(UUID tenantId, RestaurantTableDto.Request request) {
        if (repository.existsByTenantIdAndNumber(tenantId, request.number())) throw duplicate();
        return RestaurantTableDto.Response.from(repository.save(new RestaurantTable(tenantId, request.number(), request.name())));
    }
    @Transactional
    public RestaurantTableDto.Response update(UUID tenantId, UUID id, RestaurantTableDto.Request request) {
        RestaurantTable table = requireForUpdate(tenantId, id);
        if (repository.existsByTenantIdAndNumberAndIdNot(tenantId, request.number(), id)) throw duplicate();
        table.update(request.number(), request.name());
        return RestaurantTableDto.Response.from(repository.saveAndFlush(table));
    }
    @Transactional
    public RestaurantTableDto.Response status(UUID tenantId, UUID id, TableStatus status) {
        RestaurantTable table = requireForUpdate(tenantId, id);
        if (table.getStatus() == TableStatus.OCCUPIED || status == TableStatus.OCCUPIED) {
            throw new BusinessException(HttpStatus.CONFLICT, "TABLE_OCCUPIED", "Mesa ocupada é controlada pela comanda.");
        }
        table.setStatus(status);
        return RestaurantTableDto.Response.from(repository.saveAndFlush(table));
    }
    public RestaurantTable require(UUID tenantId, UUID id) {
        return repository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "TABLE_NOT_FOUND", "Mesa não encontrada."));
    }
    public RestaurantTable requireForUpdate(UUID tenantId, UUID id) {
        return repository.findForUpdate(id, tenantId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "TABLE_NOT_FOUND", "Mesa não encontrada."));
    }
    private BusinessException duplicate() { return new BusinessException(HttpStatus.CONFLICT, "TABLE_NUMBER_EXISTS", "Número de mesa já cadastrado."); }
}
