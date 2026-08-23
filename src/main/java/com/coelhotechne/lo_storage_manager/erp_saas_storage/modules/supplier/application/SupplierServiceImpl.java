package com.coelhotechne.lo_storage_manager.erp_saas_storage.modules.supplier.application;

import com.coelhotechne.lo_storage_manager.erp_saas_storage.modules.address.domain.AddressBr;
import com.coelhotechne.lo_storage_manager.erp_saas_storage.modules.supplier.api.dto.SupplierMapper;
import com.coelhotechne.lo_storage_manager.erp_saas_storage.modules.supplier.api.dto.SupplierRequest;
import com.coelhotechne.lo_storage_manager.erp_saas_storage.modules.supplier.api.dto.SupplierResponse;
import com.coelhotechne.lo_storage_manager.erp_saas_storage.modules.supplier.domain.Supplier;
import com.coelhotechne.lo_storage_manager.erp_saas_storage.modules.supplier.exceptions.SupplierNotFoundException;
import com.coelhotechne.lo_storage_manager.erp_saas_storage.modules.supplier.infrastructure.SupplierRepository;
import lombok.AllArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@AllArgsConstructor
@Service
@Log4j2
public class SupplierServiceImpl implements SupplierService{
    private final SupplierRepository repository;
    private final SupplierMapper mapper;

    @Override
    public List<SupplierResponse> findSupplierList() {
        return repository.findAll().stream().map(mapper::toResponse).toList();
    }

    @Override
    public SupplierResponse findSupplierId(UUID uuid) {
        return repository.findById(uuid).map(mapper::toResponse).orElseThrow(()->{
            log.error("Supplier id: {} not found!",uuid);
            return new SupplierNotFoundException(uuid.toString(),"Supplier not found!");
        });
    }

    @Override
    public SupplierResponse createSupplier(SupplierRequest supplierRequest) {
        Supplier entity = mapper.toEntity(supplierRequest);
        Supplier saved = repository.save(entity);
        return mapper.toResponse(saved);
    }

    @Override
    public SupplierResponse updateSupplier(UUID uuid, SupplierRequest supplierRequest) {
        Supplier updated = repository.findById(uuid).orElseThrow(()->{
            log.error("Supplier id: {} not found!",uuid);
            return new SupplierNotFoundException(uuid.toString(),"Supplier not found!");
        });
        updated.setName(supplierRequest.name());
        updated.setCnpj(supplierRequest.cnpj());
        updated.setContact(supplierRequest.contact());
        updated.setResponsibleName(supplierRequest.responsibleName());
        updated.setProductSuppliers(supplierRequest.productSuppliers());
        updated.setHiringDate(supplierRequest.hiringDate());
        updated.setContractCompletionDate(supplierRequest.contractCompletionDate());
        updated.setContractTerminationDate(supplierRequest.contractTerminationDate());
        updated.setAddressBr(supplierRequest.addressBr());
        Supplier saved = repository.save(updated);
        return mapper.toResponse(saved);
    }

    @Override
    public SupplierResponse deleteSupllier(UUID uuid) {
        Supplier findId =  repository.findById(uuid).orElseThrow(()->{
            log.error("Supplier id: {} not found!",uuid);
            return new SupplierNotFoundException(uuid.toString(),"Supplier not found!");
        });
        repository.delete(findId);
        return mapper.toResponse(findId);
    }
}
