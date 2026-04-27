package com.petshop.controller;

import com.petshop.entity.Review;
import com.petshop.entity.User;
import com.petshop.service.CartService;
import com.petshop.service.CategoryService;
import com.petshop.service.ReviewService;
import com.petshop.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/reviews")
public class ReviewController {

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private UserService userService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private CartService cartService;

    @GetMapping("/create/{orderId}")
    public String createReviewPage(@AuthenticationPrincipal UserDetails userDetails,
                                    @PathVariable Long orderId,
                                    Model model) {
        if (userDetails == null) {
            return "redirect:/login";
        }

        User user = userService.findByUsername(userDetails.getUsername()).orElse(null);
        if (user == null) {
            return "redirect:/login";
        }

        List<Map<String, Object>> unreviewedItems = reviewService.getUnreviewedItems(user.getId(), orderId);
        
        if (unreviewedItems.isEmpty()) {
            return "redirect:/orders/" + orderId;
        }

        model.addAttribute("orderId", orderId);
        model.addAttribute("unreviewedItems", unreviewedItems);
        model.addAttribute("categoryTree", categoryService.getCategoryTree());
        model.addAttribute("cartCount", cartService.getCartCount(user.getId()));

        return "review/create";
    }

    @PostMapping
    @ResponseBody
    public Map<String, Object> createReview(@AuthenticationPrincipal UserDetails userDetails,
                                              @RequestParam Long orderId,
                                              @RequestParam Long productId,
                                              @RequestParam(defaultValue = "5") Integer rating,
                                              @RequestParam String content,
                                              @RequestParam(required = false) String images,
                                              @RequestParam(defaultValue = "0") Integer isAnonymous) {
        Map<String, Object> result = new HashMap<>();
        
        if (userDetails == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return result;
        }

        try {
            User user = userService.findByUsername(userDetails.getUsername()).orElse(null);
            if (user == null) {
                result.put("success", false);
                result.put("message", "用户不存在");
                return result;
            }

            Review review = reviewService.createReview(
                user.getId(), orderId, productId, rating, content, images, isAnonymous
            );
            
            result.put("success", true);
            result.put("reviewId", review.getId());
            result.put("message", "评价提交成功，等待审核");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }

        return result;
    }

    @GetMapping
    public String myReviews(@AuthenticationPrincipal UserDetails userDetails,
                            @RequestParam(value = "page", defaultValue = "1") int page,
                            @RequestParam(value = "size", defaultValue = "10") int size,
                            Model model) {
        if (userDetails == null) {
            return "redirect:/login";
        }

        User user = userService.findByUsername(userDetails.getUsername()).orElse(null);
        if (user == null) {
            return "redirect:/login";
        }

        Page<Review> reviews = reviewService.findByUserId(user.getId(), page, size);

        model.addAttribute("reviews", reviews);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", reviews.getTotalPages());
        model.addAttribute("categoryTree", categoryService.getCategoryTree());
        model.addAttribute("cartCount", cartService.getCartCount(user.getId()));

        return "review/list";
    }

    @GetMapping("/product/{productId}")
    public String productReviews(@PathVariable Long productId,
                                  @RequestParam(value = "page", defaultValue = "1") int page,
                                  @RequestParam(value = "size", defaultValue = "10") int size,
                                  Model model) {
        Map<String, Object> reviewData = reviewService.getProductReviews(productId, page, size);

        model.addAttribute("reviewData", reviewData);
        model.addAttribute("productId", productId);
        model.addAttribute("currentPage", page);
        model.addAttribute("categoryTree", categoryService.getCategoryTree());

        return "review/product_reviews";
    }
}
