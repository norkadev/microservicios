package norkadev.com.catalog_service.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import norkadev.com.catalog_service.domain.ProductEntity;

public interface ProductRepository extends JpaRepository<ProductEntity, UUID> {

    Optional<ProductEntity> findBySku(String sku);

    @Query("SELECT p FROM ProductEntity p WHERE p.active = true")
    List<ProductEntity> findAllActiveProducts();

    boolean existsBySku(String sku);
    
}
