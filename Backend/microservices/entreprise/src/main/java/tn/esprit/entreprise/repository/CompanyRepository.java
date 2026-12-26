package tn.esprit.entreprise.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.entreprise.entity.Company;

import java.util.UUID;

public interface CompanyRepository extends JpaRepository<Company, UUID> {
}