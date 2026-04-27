package com.petshop.repository;

import com.petshop.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, Long>, JpaSpecificationExecutor<OrderItem> {
    
    List<OrderItem> findByOrderId(Long orderId);
    
    List<OrderItem> findByOrderNo(String orderNo);
    
    @Query("SELECT oi FROM OrderItem oi WHERE oi.orderId IN :orderIds")
    List<OrderItem> findByOrderIds(@Param("orderIds") List<Long> orderIds);
    
    @Query("SELECT SUM(oi.quantity) FROM OrderItem oi WHERE oi.productId = :productId")
    Integer sumQuantityByProductId(@Param("productId") Long productId);
    
    @Query("SELECT oi.productId, SUM(oi.quantity) as totalQty FROM OrderItem oi GROUP BY oi.productId ORDER BY totalQty DESC")
    List<Object[]> findTopSoldProducts();
}
