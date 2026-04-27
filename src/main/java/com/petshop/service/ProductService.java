package com.petshop.service;

import com.petshop.entity.Product;
import com.petshop.entity.Review;
import com.petshop.repository.ProductRepository;
import com.petshop.repository.ReviewRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional
public class ProductService {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    public Optional<Product> findById(Long id) {
        return productRepository.findById(id);
    }

    public Product getById(Long id) {
        return productRepository.findById(id).orElse(null);
    }

    public Page<Product> findAll(int page, int size) {
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "createTime"));
        return productRepository.findAll(pageable);
    }

    public Page<Product> findByStatus(int status, int page, int size) {
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "createTime"));
        return productRepository.findByStatusOrderByCreateTimeDesc(status, pageable);
    }

    public Page<Product> search(String keyword, int page, int size) {
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "createTime"));
        return productRepository.searchByKeyword(keyword, pageable);
    }

    public List<Product> findHotProducts() {
        Pageable pageable = PageRequest.of(0, 8, Sort.by(Sort.Direction.DESC, "sales"));
        return productRepository.findByIsHotAndStatusOrderBySalesDesc(1, 1, pageable);
    }

    public List<Product> findNewProducts() {
        Pageable pageable = PageRequest.of(0, 8, Sort.by(Sort.Direction.DESC, "createTime"));
        return productRepository.findByIsNewAndStatusOrderByCreateTimeDesc(1, 1, pageable);
    }

    public List<Product> findTopSales() {
        return productRepository.findTop8ByStatusOrderBySalesDesc(1);
    }

    public Product save(Product product) {
        return productRepository.save(product);
    }

    public void deleteById(Long id) {
        productRepository.deleteById(id);
    }

    public Map<String, Object> getProductDetail(Long productId) {
        Map<String, Object> result = new HashMap<>();
        
        Product product = productRepository.findById(productId).orElse(null);
        if (product == null) {
            return result;
        }
        
        result.put("product", product);
        
        Double avgRating = reviewRepository.calculateAverageRating(productId);
        long reviewCount = reviewRepository.countByProductIdAndStatus(productId, 1);
        
        result.put("avgRating", avgRating != null ? avgRating : 0);
        result.put("reviewCount", reviewCount);
        
        Pageable pageable = PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "createTime"));
        Page<Review> reviews = reviewRepository.findByProductIdAndStatusOrderByCreateTimeDesc(productId, 1, pageable);
        result.put("reviews", reviews.getContent());
        
        return result;
    }

    public boolean updateStock(Long productId, int quantity) {
        Optional<Product> productOpt = productRepository.findById(productId);
        if (productOpt.isPresent()) {
            Product product = productOpt.get();
            if (product.getStock() + quantity >= 0) {
                product.setStock(product.getStock() + quantity);
                productRepository.save(product);
                return true;
            }
        }
        return false;
    }

    public boolean increaseSales(Long productId, int quantity) {
        Optional<Product> productOpt = productRepository.findById(productId);
        if (productOpt.isPresent()) {
            Product product = productOpt.get();
            product.setSales(product.getSales() + quantity);
            productRepository.save(product);
            return true;
        }
        return false;
    }
}
