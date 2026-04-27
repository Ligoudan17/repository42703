package com.petshop.controller;

import com.petshop.entity.User;
import com.petshop.service.CartService;
import com.petshop.service.CategoryService;
import com.petshop.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/cart")
public class CartController {

    @Autowired
    private CartService cartService;

    @Autowired
    private UserService userService;

    @Autowired
    private CategoryService categoryService;

    @GetMapping
    public String cartPage(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        if (userDetails == null) {
            return "redirect:/login";
        }

        User user = userService.findByUsername(userDetails.getUsername()).orElse(null);
        if (user == null) {
            return "redirect:/login";
        }

        Map<String, Object> cartSummary = cartService.getCartSummary(user.getId());
        model.addAttribute("cartSummary", cartSummary);
        model.addAttribute("categoryTree", categoryService.getCategoryTree());
        model.addAttribute("cartCount", cartService.getCartCount(user.getId()));

        return "cart/index";
    }

    @PostMapping("/add")
    @ResponseBody
    public Map<String, Object> addToCart(@AuthenticationPrincipal UserDetails userDetails,
                                          @RequestParam Long productId,
                                          @RequestParam(defaultValue = "1") int quantity) {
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

            cartService.addToCart(user.getId(), productId, quantity);
            int cartCount = cartService.getCartCount(user.getId());
            
            result.put("success", true);
            result.put("cartCount", cartCount);
            result.put("message", "已添加到购物车");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }

        return result;
    }

    @PostMapping("/update")
    @ResponseBody
    public Map<String, Object> updateQuantity(@AuthenticationPrincipal UserDetails userDetails,
                                                @RequestParam Long cartId,
                                                @RequestParam int quantity) {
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

            cartService.updateQuantity(user.getId(), cartId, quantity);
            Map<String, Object> summary = cartService.getCartSummary(user.getId());
            
            result.put("success", true);
            result.put("selectedAmount", summary.get("selectedAmount"));
            result.put("totalAmount", summary.get("totalAmount"));
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }

        return result;
    }

    @PostMapping("/delete")
    @ResponseBody
    public Map<String, Object> deleteFromCart(@AuthenticationPrincipal UserDetails userDetails,
                                                @RequestParam Long cartId) {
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

            cartService.deleteFromCart(user.getId(), cartId);
            
            result.put("success", true);
            result.put("cartCount", cartService.getCartCount(user.getId()));
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }

        return result;
    }

    @PostMapping("/select")
    @ResponseBody
    public Map<String, Object> updateSelected(@AuthenticationPrincipal UserDetails userDetails,
                                                @RequestParam Long cartId,
                                                @RequestParam Integer selected) {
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

            cartService.updateSelected(user.getId(), cartId, selected);
            Map<String, Object> summary = cartService.getCartSummary(user.getId());
            
            result.put("success", true);
            result.put("selectedAmount", summary.get("selectedAmount"));
            result.put("selectedCount", summary.get("selectedCount"));
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }

        return result;
    }
}
