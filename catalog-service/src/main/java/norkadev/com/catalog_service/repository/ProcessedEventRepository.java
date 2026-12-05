package norkadev.com.catalog_service.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import norkadev.com.catalog_service.domain.ProcessedEvent;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, UUID> {
}
