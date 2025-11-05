package org.example.mgnrega.repository;

import org.example.mgnrega.model.DistrictMetricsHistory;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface HistoryRepository extends MongoRepository<DistrictMetricsHistory, String> {
}
