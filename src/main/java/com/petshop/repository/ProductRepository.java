package com.petshop.repository;

import com.petshop.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import javax.persistence.LockModeType;
import javax.persistence.QueryHint;
import java.util.List;
import java.util.Optional;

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
    
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id = :id")
    @QueryHints({@QueryHint(name = "javax.persistence.lock.timeout", value = "3000")})
    Optional<Product> findByIdWithPessimisticLock(@Param("id") Long id);
    
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id IN :ids")
    @QueryHints({@QueryHint(name = "javax.persistence.lock.timeout", value = "3000")})
    List<Product> findByIdsWithPessimisticLock(@Param("ids") List<Long> ids);
    
    @Modifying
    @Query("UPDATE Product p SET p.stock = p.stock - :quantity, p.sales = p.sales + :quantity WHERE p.id = :productId AND p.stock >= :quantity")
    int decreaseStockAndIncreaseSales(@Param("productId") Long productId, @Param("quantity") int quantity);
    
    @Modifying
    @Query("UPDATE Product p SET p.stock = p.stock + :quantity, p.sales = p.sales - :quantity WHERE p.id = :productId AND p.sales >= :quantity")
    int increaseStockAndDecreaseSales(@Param("productId") Long productId, @Param("quantity") int quantity);
    
    @Modifying
    @Query("UPDATE Product p SET p.stock = p.stock + :quantity WHERE p.id = :productId")
    int increaseStock(@Param("productId") Long productId, @Param("quantity") int quantity);
    
    @Modifying
    @Query("UPDATE Product p SET p.stock = p.stock - :quantity WHERE p.id = :productId AND p.stock >= :quantity")
    int decreaseStock(@Param("productId") Long productId, @Param("quantity") int quantity);
}
