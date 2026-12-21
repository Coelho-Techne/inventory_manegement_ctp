package com.coelhotechne.inventory_management_ctp.modules.customer.domain;

import com.coelhotechne.inventory_management_ctp.modules.globalClass.crypto.BlindIndex;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import org.springframework.stereotype.Component;

@Component
public class CustomerIndexListener {

    private final BlindIndex blindIndex;

    public CustomerIndexListener(BlindIndex blindIndex) {
        this.blindIndex = blindIndex;
    }

    @PrePersist
    @PreUpdate
    void index(Customer customer) {
        customer.setDocumentHash(blindIndex.hash(customer.getDocument()));
    }
}
