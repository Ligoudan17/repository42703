package com.petshop.repository;

import com.petshop.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {
    
    Optional<Order> findByOrderNo(String orderNo);
    
    Page<Order> findByUserIdOrderByCreateTimeDesc(Long userId, Pageable pageable);
    
    Page<Order> findByUserIdAndStatusOrderByCreateTimeDesc(Long userId, Integer status, Pageable pageable);
    
    List<Order> findByStatusAndCreateTimeBefore(Integer status, LocalDateTime createTime);
    
    @Query("SELECT COUNT(o) FROM Order o WHERE o.status = :status")
    long countByStatus(@Param("status") Integer status);
    
    @Query("SELECT COALESCE(SUM(o.payAmount), 0) FROM Order o WHERE o.status >= 3")
    Double calculateTotalSales();
    
    @Query("SELECT COALESCE(SUM(o.payAmount), 0) FROM Order o WHERE o.status >= 3 AND o.createTime BETWEEN :start AND :end")
    Double calculateSalesBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
    
    @Query("SELECT COUNT(o) FROM Order o WHERE o.createTime BETWEEN :start AND :end")
    long countOrdersBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
