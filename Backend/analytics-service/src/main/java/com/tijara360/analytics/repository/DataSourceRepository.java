package com.tijara360.analytics.repository;

import com.tijara360.analytics.domain.DataSource;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DataSourceRepository extends JpaRepository<DataSource, Long> {
    Optional<DataSource> findByServiceName(String serviceName);
}
