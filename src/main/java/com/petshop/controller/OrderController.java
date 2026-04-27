package com.petshop.controller;

import com.petshop.entity.Order;
import com.petshop.entity.User;
import com.petshop.service.CartService;
import com.petshop.service.CategoryService;
import com.petshop.service.OrderService;
import com.petshop.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/orders")
public class OrderController {

    @Autowired
    private OrderService orderService;

    @Autowired
    private CartService cartService;

    @Autowired
    private UserService userService;

    @Autowired
    private CategoryService categoryService;

    @GetMapping("/checkout")
    public String checkout(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        if (userDetails == null) {
            return "redirect:/login";
        }

        User user = userService.findByUsername(userDetails.getUsername()).orElse(null);
        if (user == null) {
            return "redirect:/login";
        }

        Map<String, Object> cartSummary = cartService.getCartSummary(user.getId());
        
        if ((Integer) cartSummary.get("selectedCount") == 0) {
            return "redirect:/cart";
        }

        model.addAttribute("cartSummary", cartSummary);
        model.addAttribute("user", user);
        model.addAttribute("categoryTree", categoryService.getCategoryTree());

        return "order/checkout";
    }

    @PostMapping("/create")
    @ResponseBody
    public Map<String, Object> createOrder(@AuthenticationPrincipal UserDetails userDetails,
                                             @RequestParam String receiverName,
                                             @RequestParam String receiverPhone,
                                             @RequestParam String receiverAddress,
                                             @RequestParam(required = false) String remark,
                                             @RequestParam(defaultValue = "1") Integer paymentType) {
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

            Map<String, Object> orderResult = orderService.createOrder(
                user.getId(), receiverName, receiverPhone, receiverAddress, remark, paymentType
            );
            
            result.put("success", true);
            result.put("orderId", orderResult.get("orderId"));
            result.put("orderNo", orderResult.get("orderNo"));
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }

        return result;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal UserDetails userDetails,
                       @RequestParam(value = "status", required = false) Integer status,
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

        Page<Order> orders;
        if (status != null) {
            orders = orderService.findByUserIdAndStatus(user.getId(), status, page, size);
        } else {
            orders = orderService.findByUserId(user.getId(), page, size);
        }

        model.addAttribute("orders", orders);
        model.addAttribute("status", status);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", orders.getTotalPages());
        model.addAttribute("categoryTree", categoryService.getCategoryTree());
        model.addAttribute("cartCount", cartService.getCartCount(user.getId()));

        return "order/list";
    }

    @GetMapping("/{id}")
    public String detail(@AuthenticationPrincipal UserDetails userDetails,
                         @PathVariable Long id,
                         Model model) {
        if (userDetails == null) {
            return "redirect:/login";
        }

        User user = userService.findByUsername(userDetails.getUsername()).orElse(null);
        if (user == null) {
            return "redirect:/login";
        }

        Map<String, Object> orderDetail = orderService.getOrderDetail(id, user.getId());
        if (orderDetail == null) {
            return "redirect:/orders";
        }

        model.addAttribute("orderDetail", orderDetail);
        model.addAttribute("categoryTree", categoryService.getCategoryTree());
        model.addAttribute("cartCount", cartService.getCartCount(user.getId()));

        return "order/detail";
    }

    @PostMapping("/{id}/pay")
    @ResponseBody
    public Map<String, Object> pay(@AuthenticationPrincipal UserDetails userDetails,
                                     @PathVariable Long id) {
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

            boolean success = orderService.payOrder(id, user.getId());
            if (success) {
                result.put("success", true);
                result.put("message", "支付成功");
            } else {
                result.put("success", false);
                result.put("message", "支付失败");
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }

        return result;
    }

    @PostMapping("/{id}/cancel")
    @ResponseBody
    public Map<String, Object> cancel(@AuthenticationPrincipal UserDetails userDetails,
                                        @PathVariable Long id) {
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

            boolean success = orderService.cancelOrder(id, user.getId());
            if (success) {
                result.put("success", true);
                result.put("message", "订单已取消");
            } else {
                result.put("success", false);
                result.put("message", "取消失败");
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }

        return result;
    }

    @PostMapping("/{id}/confirm")
    @ResponseBody
    public Map<String, Object> confirmReceive(@AuthenticationPrincipal UserDetails userDetails,
                                                @PathVariable Long id) {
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

            boolean success = orderService.confirmReceive(id, user.getId());
            if (success) {
                result.put("success", true);
                result.put("message", "确认收货成功");
            } else {
                result.put("success", false);
                result.put("message", "确认失败");
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }

        return result;
    }
}
