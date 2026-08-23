package com.coelhotechne.lo_storage_manager.erp_saas_storage.modules.supplier.api.dto;

import com.coelhotechne.lo_storage_manager.erp_saas_storage.modules.globalClass.mapper.GenericMapper;
import com.coelhotechne.lo_storage_manager.erp_saas_storage.modules.supplier.domain.Supplier;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class SupplierMapper implements GenericMapper<Supplier,SupplierResponse,SupplierRequest> {
    @Override
    public Supplier toEntity(SupplierRequest request) {
        Objects.requireNonNull(request,"Request cannot be null");
        Supplier supplier = new Supplier();
        supplier.setName(request.name());
        supplier.setCnpj(request.cnpj());
        supplier.setContact(request.contact());
        supplier.setResponsibleName(request.responsibleName());
        supplier.setHiringDate(request.hiringDate());
        supplier.setContractCompletionDate(request.contractCompletionDate());
        supplier.setContractTerminationDate(request.contractTerminationDate());
        supplier.setAddressBr(request.addressBr());
        return supplier;
    }

    @Override
    public SupplierResponse toResponse(Supplier entity) {
        Objects.requireNonNull(entity,"Entity cannot be null");
        return new SupplierResponse(
                entity.getUuid(),
                entity.getName(),
                entity.getCnpj(),
                entity.getContact(),
                entity.getResponsibleName(),
                entity.getHiringDate(),
                entity.getContractCompletionDate(),
                entity.getContractTerminationDate(),
                entity.getProductSuppliers(),
                entity.getCreatedBy(),
                entity.getLastModifiedBy(),
                entity.getVersion(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
