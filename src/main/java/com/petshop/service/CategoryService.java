package com.petshop.service;

import com.petshop.entity.Category;
import com.petshop.repository.CategoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional
public class CategoryService {

    @Autowired
    private CategoryRepository categoryRepository;

    public Optional<Category> findById(Long id) {
        return categoryRepository.findById(id);
    }

    public List<Category> findAll() {
        return categoryRepository.findAll();
    }

    public List<Category> findByParentId(Long parentId) {
        return categoryRepository.findByParentIdOrderBySortAsc(parentId);
    }

    public List<Category> findActiveByParentId(Long parentId) {
        List<Category> all = categoryRepository.findByParentIdOrderBySortAsc(parentId);
        List<Category> result = new ArrayList<>();
        for (Category c : all) {
            if (c.getStatus() == 1) {
                result.add(c);
            }
        }
        return result;
    }

    public List<Map<String, Object>> getCategoryTree() {
        List<Category> firstLevel = findActiveByParentId(0L);
        List<Map<String, Object>> tree = new ArrayList<>();
        
        for (Category first : firstLevel) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", first.getId());
            item.put("name", first.getName());
            item.put("icon", first.getIcon());
            item.put("sort", first.getSort());
            
            List<Category> secondLevel = findActiveByParentId(first.getId());
            item.put("children", secondLevel);
            
            tree.add(item);
        }
        
        return tree;
    }

    public Category save(Category category) {
        return categoryRepository.save(category);
    }

    public void deleteById(Long id) {
        categoryRepository.deleteById(id);
    }

    public boolean existsByNameAndParentId(String name, Long parentId) {
        return categoryRepository.existsByNameAndParentId(name, parentId);
    }

    public List<Long> getAllChildIds(Long categoryId) {
        List<Long> ids = new ArrayList<>();
        ids.add(categoryId);
        
        List<Category> children = findByParentId(categoryId);
        for (Category child : children) {
            ids.add(child.getId());
            ids.addAll(getAllChildIds(child.getId()));
        }
        
        return ids;
    }
}
