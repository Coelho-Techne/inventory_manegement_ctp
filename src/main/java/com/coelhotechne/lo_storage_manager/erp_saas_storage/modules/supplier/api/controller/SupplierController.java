package com.coelhotechne.lo_storage_manager.erp_saas_storage.modules.supplier.api.controller;

import com.coelhotechne.lo_storage_manager.erp_saas_storage.modules.supplier.api.dto.SupplierRequest;
import com.coelhotechne.lo_storage_manager.erp_saas_storage.modules.supplier.api.dto.SupplierResponse;
import com.coelhotechne.lo_storage_manager.erp_saas_storage.modules.supplier.application.SupplierService;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@AllArgsConstructor
@RequestMapping(value = "/api/v1/supplier",produces = MediaType.APPLICATION_JSON_VALUE)
public class SupplierController {
    private final SupplierService service;

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<SupplierResponse>>findSupplierList(){
        return ResponseEntity.status(HttpStatus.FOUND).body(service.findSupplierList());
    }
    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SupplierResponse>findSupplierId(@PathVariable UUID id){
        return ResponseEntity.status(HttpStatus.FOUND).body(service.findSupplierId(id));
    }
    @PostMapping(value = "/{id}",produces = MediaType.APPLICATION_JSON_VALUE,consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SupplierResponse>createSupplier(@RequestBody SupplierRequest request){
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createSupplier(request));
    }
    @PutMapping(value = "/{id}",produces = MediaType.APPLICATION_JSON_VALUE,consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SupplierResponse>updateSupplier(@PathVariable UUID id, @RequestBody SupplierRequest request){
        return ResponseEntity.status(HttpStatus.OK).body(service.updateSupplier(id,request));
    }

    @DeleteMapping(value = "/{id}")
    public ResponseEntity<SupplierResponse>deleteSupplier(@RequestBody UUID id){
        return ResponseEntity.status(HttpStatus.NO_CONTENT).body(service.deleteSupllier(id));
    }
}
