package com.coelhotechne.inventory_management_ctp.modules.customer.domain;

import com.coelhotechne.inventory_management_ctp.modules.address.domain.AddressBr;
import com.coelhotechne.inventory_management_ctp.modules.customer.domain.enums.PersonType;
import com.coelhotechne.inventory_management_ctp.modules.globalClass.crypto.EncryptedStringConverter;
import com.coelhotechne.inventory_management_ctp.modules.globalClass.entities.TenantEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

//Dados pessoais (LGPD) cifrados com AES-256-GCM; o documento e indexado por HMAC para busca e unicidade
@Getter
@Setter
@Entity
@NoArgsConstructor
@Table(name = "customer", uniqueConstraints =
        @UniqueConstraint(name = "uk_customer_document", columnNames = {"tenant_id", "document_hash"}))
@EntityListeners({AuditingEntityListener.class, CustomerIndexListener.class})
public class Customer extends TenantEntity {
    // nome ou razão social
    @Column(nullable = false)
    private String name;
    @Enumerated(EnumType.STRING)
    @Column(name = "person_type", nullable = false, length = 20)
    private PersonType personType;
    //CPF ou CNPJ sem mascara
    @Convert(converter = EncryptedStringConverter.class)
    @Column(length = 512)
    private String document;
    @Column(name = "document_hash", length = 64)
    private String documentHash;
    //Inscricao estadual
    @Column(name = "state_registration", length = 20)
    private String stateRegistration;
    @Convert(converter = EncryptedStringConverter.class)
    @Column(length = 512)
    private String email;
    @Convert(converter = EncryptedStringConverter.class)
    @Column(length = 512)
    private String phone;
    //Opcional: venda de balcao normalmente nao tem endereco
    @Embedded
    private AddressBr addressBr;
    @Column(length = 500)
    private String note;
    @Column(nullable = false)
    private boolean active = true;
    //Preenchido quando o titular pede a exclusao dos dados (LGPD art. 18)
    @Column(name = "anonymized_at")
    private LocalDateTime anonymizedAt;
}
