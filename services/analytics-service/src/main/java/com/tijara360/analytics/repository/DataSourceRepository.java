package com.tijara360.analytics.repository;

import com.tijara360.analytics.entity.DataSource;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DataSourceRepository extends JpaRepository<DataSource, Long> {

    Optional<DataSource> findFirstByServiceNameAndProjectId(String serviceName, Long projectId);

    Optional<DataSource> findFirstByServiceNameAndProjectIdIsNull(String serviceName);

    List<DataSource> findByProjectId(Long projectId);
}
