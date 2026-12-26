package com.blossom.ecommerce.product.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@DiscriminatorValue("DIGITAL")
@Getter
@Setter
@NoArgsConstructor
public class DigitalProductEntity extends ProductEntity {

    // Nullable in the shared table; a CHECK constraint requires it for digital products.
    @Column(name = "download_url", length = 2048)
    private String downloadUrl;
}
