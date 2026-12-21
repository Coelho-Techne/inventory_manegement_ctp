package com.coelhotechne.inventory_management_ctp.modules.customer.domain;

import com.coelhotechne.inventory_management_ctp.modules.customer.domain.enums.ContactType;
import com.coelhotechne.inventory_management_ctp.modules.globalClass.entities.TenantEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.annotation.JsonNaming;

@Getter
@Setter
@Entity
@Table(name = "customer_contact")
@NoArgsConstructor
@EntityListeners(AuditingEntityListener.class)
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class CostumerContact extends TenantEntity {
    @Column(name = "contact")
    private String contact;
    @Enumerated(EnumType.STRING)
    @Column(name = "contact_type")
    private ContactType contactType;
}
