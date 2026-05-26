package com.evcharge.repository;

import com.evcharge.model.Report;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.Date;
import java.util.List;

@Repository
public interface ReportRepository extends JpaRepository<Report, Integer> {
    
    List<Report> findByPeriod(String period);
    
    List<Report> findByGeneratedAtBetween(Date startDate, Date endDate);
    
    @Query("SELECT r FROM Report r ORDER BY r.generatedAt DESC")
    List<Report> findAllOrderByDateDesc();
}