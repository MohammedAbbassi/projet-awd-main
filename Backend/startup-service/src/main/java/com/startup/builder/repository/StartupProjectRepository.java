package com.startup.builder.repository;
import com.startup.builder.entity.StartupProject;
import org.springframework.data.jpa.repository.JpaRepository;
public interface StartupProjectRepository extends JpaRepository<StartupProject, Long> {}