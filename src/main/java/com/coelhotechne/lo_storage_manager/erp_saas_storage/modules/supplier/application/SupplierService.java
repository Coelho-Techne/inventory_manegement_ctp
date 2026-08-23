package com.coelhotechne.lo_storage_manager.erp_saas_storage.modules.supplier.application;

import com.coelhotechne.lo_storage_manager.erp_saas_storage.modules.supplier.api.dto.SupplierRequest;
import com.coelhotechne.lo_storage_manager.erp_saas_storage.modules.supplier.api.dto.SupplierResponse;

import java.util.List;
import java.util.UUID;

public interface SupplierService {
    List<SupplierResponse>findSupplierList();
    SupplierResponse findSupplierId(UUID uuid);
    SupplierResponse createSupplier(SupplierRequest supplierRequest);
    SupplierResponse updateSupplier(UUID uuid, SupplierRequest supplierRequest);
    SupplierResponse deleteSupllier(UUID uuid);

}
