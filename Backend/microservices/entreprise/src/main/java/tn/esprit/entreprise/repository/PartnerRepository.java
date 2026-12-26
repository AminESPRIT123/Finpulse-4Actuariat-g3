
package tn.esprit.entreprise.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.entreprise.entity.Partner;

import java.util.List;
import java.util.UUID;

public interface PartnerRepository extends JpaRepository<Partner, UUID> {

    // Rechercher tous les partenaires d'une entreprise
    List<Partner> findByCompanyId(UUID companyId);

    // Rechercher les partenaires d'une entreprise selon leur type
    List<Partner> findByCompanyIdAndType(UUID companyId, Partner.Type type);
}
