package com.blossom.ecommerce.product.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@DiscriminatorValue("PHYSICAL")
@Getter
@Setter
@NoArgsConstructor
public class PhysicalProductEntity extends ProductEntity {

    // Nullable in the shared table; a CHECK constraint requires it for physical products.
    private Integer stock;

    @Column(precision = 10, scale = 3)
    private BigDecimal weight;
}
