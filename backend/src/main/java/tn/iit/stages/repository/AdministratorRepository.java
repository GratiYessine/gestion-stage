package tn.iit.stages.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.stages.domain.Administrator;

public interface AdministratorRepository extends JpaRepository<Administrator, Long> {

}
