package com.lmoving.intranet.client.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.lmoving.intranet.client.ClientAlias;

public interface ClientAliasRepository extends JpaRepository<ClientAlias, Long> {
    List<ClientAlias> findAllByClientIdOrderByAliasAsc(Long clientId);
    List<ClientAlias> findAllByActiveTrue();
    Optional<ClientAlias> findByNormalizedAlias(String normalizedAlias);
}
