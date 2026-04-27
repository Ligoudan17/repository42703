package com.petshop.repository;

import com.petshop.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
    
    Page<Product> findByStatusOrderByCreateTimeDesc(Integer status, Pageable pageable);
    
    Page<Product> findByCategoryIdInAndStatusOrderByCreateTimeDesc(List<Long> categoryIds, Integer status, Pageable pageable);
    
    @Query("SELECT p FROM Product p WHERE p.status = 1 AND (p.name LIKE %:keyword% OR p.subtitle LIKE %:keyword%) ORDER BY p.createTime DESC")
    Page<Product> searchByKeyword(@Param("keyword") String keyword, Pageable pageable);
    
    List<Product> findByIsHotAndStatusOrderBySalesDesc(Integer isHot, Integer status, Pageable pageable);
    
    List<Product> findByIsNewAndStatusOrderByCreateTimeDesc(Integer isNew, Integer status, Pageable pageable);
    
    List<Product> findTop8ByStatusOrderBySalesDesc(Integer status);
    
    @Query("SELECT p FROM Product p WHERE p.status = 1 AND p.id IN :ids")
    List<Product> findByIds(@Param("ids") List<Long> ids);
}
