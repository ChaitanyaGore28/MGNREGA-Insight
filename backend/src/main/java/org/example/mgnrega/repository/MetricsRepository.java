package org.example.mgnrega.repository;

import org.example.mgnrega.model.DistrictMetrics;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface MetricsRepository extends MongoRepository<DistrictMetrics, String> {
    DistrictMetrics findFirstByDistrictCodeAndMonth(String districtCode, String month);
    List<DistrictMetrics> findByDistrictCodeOrderByFetchedAtDesc(String districtCode);
    List<DistrictMetrics> findByMonthAndStateName(String month, String stateName);
}
