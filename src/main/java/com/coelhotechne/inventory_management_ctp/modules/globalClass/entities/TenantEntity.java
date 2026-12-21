package com.coelhotechne.inventory_management_ctp.modules.globalClass.entities;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import org.hibernate.annotations.TenantId;

import java.util.UUID;

//Base das entidades que pertencem a uma empresa. O Hibernate preenche e filtra o tenant_id sozinho
@Getter
@MappedSuperclass
public abstract class TenantEntity extends BaseEntity {
    @TenantId
    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;
}
