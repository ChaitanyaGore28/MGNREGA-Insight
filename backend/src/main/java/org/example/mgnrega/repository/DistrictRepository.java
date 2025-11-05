package org.example.mgnrega.repository;

import org.example.mgnrega.model.District;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;

public interface DistrictRepository extends MongoRepository<District, String> {
    Optional<District> findByNameIgnoreCase(String name);
}
