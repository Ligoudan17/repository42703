package com.petshop.repository;

import com.petshop.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long>, JpaSpecificationExecutor<Review> {
    
    Page<Review> findByProductIdAndStatusOrderByCreateTimeDesc(Long productId, Integer status, Pageable pageable);
    
    Page<Review> findByUserIdOrderByCreateTimeDesc(Long userId, Pageable pageable);
    
    Page<Review> findByStatusOrderByCreateTimeDesc(Integer status, Pageable pageable);
    
    Optional<Review> findByOrderIdAndProductId(Long orderId, Long productId);
    
    boolean existsByOrderIdAndProductId(Long orderId, Long productId);
    
    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.productId = :productId AND r.status = 1")
    Double calculateAverageRating(@Param("productId") Long productId);
    
    @Query("SELECT COUNT(r) FROM Review r WHERE r.productId = :productId AND r.status = 1")
    long countByProductIdAndStatus(@Param("productId") Long productId);
    
    @Query("SELECT r.rating, COUNT(r) FROM Review r WHERE r.productId = :productId AND r.status = 1 GROUP BY r.rating")
    List<Object[]> countRatingsByProductId(@Param("productId") Long productId);
}
