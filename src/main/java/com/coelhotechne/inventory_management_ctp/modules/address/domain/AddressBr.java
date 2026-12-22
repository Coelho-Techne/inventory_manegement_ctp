package com.coelhotechne.inventory_management_ctp.modules.address.domain;

import com.coelhotechne.inventory_management_ctp.modules.address.domain.enums.StateBr;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

//Classe em portugues
@Embeddable
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class AddressBr {
    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String logradouro;
    @NotBlank
    @Size(max = 10)
    @Column(nullable = false, length = 10)
    private String numero;
    @Size(max = 100)
    @Column(length = 100)
    private String complemento;
    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, length = 100 )
    private String bairro;
    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String cidade;
    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 2)
    private StateBr estado;
    @NotBlank
    @Column(nullable = false, length = 10)
    @Pattern(regexp = "\\d{5}-\\d{3}", message = "O campo 'cep' deve ter o formato '12345-678'")
    private String cep;
}
