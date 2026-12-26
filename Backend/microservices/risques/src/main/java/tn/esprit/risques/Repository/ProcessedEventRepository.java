package tn.esprit.risques.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.risques.entity.ProcessedEvent;

import java.util.UUID;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, UUID> {
}