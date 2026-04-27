package com.petshop.repository;

import com.petshop.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long>, JpaSpecificationExecutor<Category> {
    
    List<Category> findByParentIdOrderBySortAsc(Long parentId);
    
    List<Category> findByStatusOrderBySortAsc(Integer status);
    
    boolean existsByNameAndParentId(String name, Long parentId);
}
