package com.petcare.api.repositories;

import com.petcare.api.model.ServiceReport;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceReportRepository extends JpaRepository<ServiceReport, Integer> {
}
