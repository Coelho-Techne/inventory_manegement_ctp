package com.coelhotechne.lo_storage_manager.erp_saas_storage.modules.supplier.api.dto;

import com.coelhotechne.lo_storage_manager.erp_saas_storage.modules.address.domain.AddressBr;
import com.coelhotechne.lo_storage_manager.erp_saas_storage.modules.product.ProductSupplier;
import com.coelhotechne.lo_storage_manager.erp_saas_storage.modules.supplier.domain.Supplier;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.br.CNPJ;

import java.time.LocalDateTime;
import java.util.List;

public record SupplierRequest(
        @NotBlank
        String name,
        @NotBlank
        @CNPJ
        String cnpj,
        @NotBlank
        String contact,
        String responsibleName,
        List<ProductSupplier> productSuppliers,
        @NotNull
        @JsonFormat(
                pattern = "dd/MM/yyyy HH:mm:ss",
                shape = JsonFormat.Shape.STRING
        )
        LocalDateTime hiringDate,
        @JsonFormat(
                pattern = "dd/MM/yyyy HH:mm:ss",
                shape = JsonFormat.Shape.STRING
        )
        LocalDateTime contractCompletionDate,
        @JsonFormat(
                pattern = "dd/MM/yyyy HH:mm:ss",
                shape = JsonFormat.Shape.STRING
        )
        LocalDateTime contractTerminationDate,
        AddressBr addressBr
) {
    public static Supplier toEntity(SupplierRequest supplierRequest){
        Supplier supplier = new Supplier();
        supplier.setName(supplierRequest.name());
        supplier.setCnpj(supplierRequest.cnpj());
        supplier.setContact(supplierRequest.contact());
        supplier.setResponsibleName(supplierRequest.responsibleName());
        supplier.setHiringDate(supplierRequest.hiringDate());
        supplier.setContractCompletionDate(supplierRequest.contractCompletionDate());
        supplier.setContractTerminationDate(supplierRequest.contractTerminationDate());
        supplier.setAddressBr(supplierRequest.addressBr());
        return supplier;
    }
}