package com.example.taskapp;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CardRepository extends JpaRepository<Card, Long> {
    List<Card> findByColumnIdOrderBySortOrderAscIdAsc(Long columnId);
}
