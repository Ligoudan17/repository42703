package com.petshop.service;

import com.petshop.entity.Order;
import com.petshop.entity.OrderItem;
import com.petshop.entity.Review;
import com.petshop.repository.OrderItemRepository;
import com.petshop.repository.OrderRepository;
import com.petshop.repository.ReviewRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional
public class ReviewService {

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    public Optional<Review> findById(Long id) {
        return reviewRepository.findById(id);
    }

    public Page<Review> findByProductId(Long productId, int page, int size) {
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "createTime"));
        return reviewRepository.findByProductIdAndStatusOrderByCreateTimeDesc(productId, 1, pageable);
    }

    public Page<Review> findByUserId(Long userId, int page, int size) {
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "createTime"));
        return reviewRepository.findByUserIdOrderByCreateTimeDesc(userId, pageable);
    }

    public Page<Review> findPendingReviews(int page, int size) {
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "createTime"));
        return reviewRepository.findByStatusOrderByCreateTimeDesc(0, pageable);
    }

    public Page<Review> findAllReviews(int page, int size) {
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "createTime"));
        return reviewRepository.findAll(pageable);
    }

    public Review createReview(Long userId, Long orderId, Long productId, Integer rating, 
                                 String content, String images, Integer isAnonymous) {
        Optional<Order> orderOpt = orderRepository.findById(orderId);
        if (!orderOpt.isPresent()) {
            throw new RuntimeException("订单不存在");
        }
        
        Order order = orderOpt.get();
        if (!order.getUserId().equals(userId)) {
            throw new RuntimeException("无权评价此订单");
        }
        
        if (order.getStatus() != 3) {
            throw new RuntimeException("订单未完成，无法评价");
        }
        
        if (reviewRepository.existsByOrderIdAndProductId(orderId, productId)) {
            throw new RuntimeException("该商品已评价过");
        }
        
        List<OrderItem> items = orderItemRepository.findByOrderId(orderId);
        boolean hasProduct = false;
        for (OrderItem item : items) {
            if (item.getProductId().equals(productId)) {
                hasProduct = true;
                break;
            }
        }
        if (!hasProduct) {
            throw new RuntimeException("订单中不包含该商品");
        }
        
        Review review = new Review();
        review.setUserId(userId);
        review.setOrderId(orderId);
        review.setProductId(productId);
        review.setRating(rating != null ? rating : 5);
        review.setContent(content);
        review.setImages(images);
        review.setStatus(0);
        review.setIsAnonymous(isAnonymous != null ? isAnonymous : 0);
        
        return reviewRepository.save(review);
    }

    public boolean approveReview(Long reviewId) {
        Optional<Review> reviewOpt = reviewRepository.findById(reviewId);
        if (reviewOpt.isPresent()) {
            Review review = reviewOpt.get();
            review.setStatus(1);
            reviewRepository.save(review);
            return true;
        }
        return false;
    }

    public boolean rejectReview(Long reviewId, String reply) {
        Optional<Review> reviewOpt = reviewRepository.findById(reviewId);
        if (reviewOpt.isPresent()) {
            Review review = reviewOpt.get();
            review.setStatus(2);
            review.setReply(reply);
            reviewRepository.save(review);
            return true;
        }
        return false;
    }

    public Map<String, Object> getProductReviews(Long productId, int page, int size) {
        Map<String, Object> result = new HashMap<>();
        
        Page<Review> reviews = findByProductId(productId, page, size);
        result.put("reviews", reviews);
        
        Double avgRating = reviewRepository.calculateAverageRating(productId);
        long totalReviews = reviewRepository.countByProductIdAndStatus(productId, 1);
        result.put("avgRating", avgRating != null ? avgRating : 0);
        result.put("totalReviews", totalReviews);
        
        List<Object[]> ratingCounts = reviewRepository.countRatingsByProductId(productId);
        Map<Integer, Long> ratingDistribution = new HashMap<>();
        for (int i = 1; i <= 5; i++) {
            ratingDistribution.put(i, 0L);
        }
        for (Object[] row : ratingCounts) {
            Integer rating = (Integer) row[0];
            Long count = (Long) row[1];
            ratingDistribution.put(rating, count);
        }
        result.put("ratingDistribution", ratingDistribution);
        
        return result;
    }

    public List<Map<String, Object>> getUnreviewedItems(Long userId, Long orderId) {
        List<Map<String, Object>> result = new ArrayList<>();
        
        Optional<Order> orderOpt = orderRepository.findById(orderId);
        if (!orderOpt.isPresent() || !orderOpt.get().getUserId().equals(userId) || orderOpt.get().getStatus() != 3) {
            return result;
        }
        
        List<OrderItem> items = orderItemRepository.findByOrderId(orderId);
        for (OrderItem item : items) {
            boolean hasReviewed = reviewRepository.existsByOrderIdAndProductId(orderId, item.getProductId());
            if (!hasReviewed) {
                Map<String, Object> itemMap = new HashMap<>();
                itemMap.put("productId", item.getProductId());
                itemMap.put("productName", item.getProductName());
                itemMap.put("productImage", item.getProductImage());
                itemMap.put("quantity", item.getQuantity());
                itemMap.put("unitPrice", item.getCurrentUnitPrice());
                result.add(itemMap);
            }
        }
        
        return result;
    }
}
