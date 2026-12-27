package com.example.taskapp;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface CardRepository extends JpaRepository<Card, Long>, JpaSpecificationExecutor<Card> {
    List<Card> findByColumnIdOrderBySortOrderAscIdAsc(Long columnId);
    long countByColumnId(Long columnId);
}
