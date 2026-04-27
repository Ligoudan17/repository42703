package com.petshop.repository;

import com.petshop.entity.Cart;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CartRepository extends JpaRepository<Cart, Long>, JpaSpecificationExecutor<Cart> {
    
    List<Cart> findByUserIdOrderByCreateTimeDesc(Long userId);
    
    Optional<Cart> findByUserIdAndProductId(Long userId, Long productId);
    
    @Modifying
    @Query("UPDATE Cart c SET c.selected = :selected WHERE c.userId = :userId AND c.id IN :ids")
    void updateSelected(@Param("userId") Long userId, @Param("ids") List<Long> ids, @Param("selected") Integer selected);
    
    @Modifying
    @Query("DELETE FROM Cart c WHERE c.userId = :userId AND c.id IN :ids")
    void deleteByUserIdAndIds(@Param("userId") Long userId, @Param("ids") List<Long> ids);
    
    @Modifying
    @Query("DELETE FROM Cart c WHERE c.userId = :userId")
    void deleteByUserId(@Param("userId") Long userId);
    
    int countByUserId(Long userId);
}
