package tn.esprit.entreprise.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.entreprise.entity.Partner;

import java.util.UUID;

public interface PartnerRepository extends JpaRepository<Partner, UUID> {
}