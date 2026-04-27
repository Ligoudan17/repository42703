package com.petshop.controller;

import com.petshop.entity.Admin;
import com.petshop.entity.Category;
import com.petshop.entity.Order;
import com.petshop.entity.Product;
import com.petshop.entity.Review;
import com.petshop.entity.User;
import com.petshop.service.AdminService;
import com.petshop.service.CategoryService;
import com.petshop.service.OrderService;
import com.petshop.service.ProductService;
import com.petshop.service.ReviewService;
import com.petshop.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpSession;
import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/admin")
public class AdminController {

    @Autowired
    private AdminService adminService;

    @Autowired
    private UserService userService;

    @Autowired
    private ProductService productService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private ReviewService reviewService;

    @GetMapping("/login")
    public String loginPage(@RequestParam(value = "error", required = false) String error,
                            Model model) {
        if (error != null) {
            model.addAttribute("errorMessage", "用户名或密码错误");
        }
        return "admin/login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String username,
                        @RequestParam String password,
                        HttpSession session,
                        RedirectAttributes redirectAttributes) {
        try {
            Admin admin = adminService.login(username, password);
            session.setAttribute("admin", admin);
            return "redirect:/admin/dashboard";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/login?error";
        }
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.removeAttribute("admin");
        return "redirect:/admin/login";
    }

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            return "redirect:/admin/login";
        }

        Map<String, Object> stats = orderService.getSalesStatistics();
        model.addAttribute("stats", stats);
        model.addAttribute("admin", admin);

        return "admin/dashboard";
    }

    @GetMapping("/users")
    public String userList(@RequestParam(value = "page", defaultValue = "1") int page,
                           @RequestParam(value = "size", defaultValue = "10") int size,
                           HttpSession session, Model model) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            return "redirect:/admin/login";
        }

        Page<User> users = userService.findAll(page, size);
        model.addAttribute("users", users);
        model.addAttribute("currentPage", page);
        model.addAttribute("admin", admin);

        return "admin/user_list";
    }

    @PostMapping("/users/{id}/toggle-status")
    @ResponseBody
    public Map<String, Object> toggleUserStatus(@PathVariable Long id,
                                                  @RequestParam Integer status,
                                                  HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return result;
        }

        try {
            User user = userService.findById(id).orElse(null);
            if (user != null) {
                user.setStatus(status);
                userService.update(user);
                result.put("success", true);
            } else {
                result.put("success", false);
                result.put("message", "用户不存在");
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }

        return result;
    }

    @GetMapping("/products")
    public String productList(@RequestParam(value = "page", defaultValue = "1") int page,
                              @RequestParam(value = "size", defaultValue = "10") int size,
                              HttpSession session, Model model) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            return "redirect:/admin/login";
        }

        Page<Product> products = productService.findAll(page, size);
        model.addAttribute("products", products);
        model.addAttribute("currentPage", page);
        model.addAttribute("admin", admin);

        return "admin/product_list";
    }

    @GetMapping("/products/create")
    public String createProductPage(HttpSession session, Model model) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            return "redirect:/admin/login";
        }

        model.addAttribute("categories", categoryService.getCategoryTree());
        model.addAttribute("admin", admin);

        return "admin/product_form";
    }

    @GetMapping("/products/{id}/edit")
    public String editProductPage(@PathVariable Long id,
                                   HttpSession session, Model model) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            return "redirect:/admin/login";
        }

        Product product = productService.getById(id);
        model.addAttribute("product", product);
        model.addAttribute("categories", categoryService.getCategoryTree());
        model.addAttribute("admin", admin);

        return "admin/product_form";
    }

    @PostMapping("/products")
    public String saveProduct(@ModelAttribute Product product,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            return "redirect:/admin/login";
        }

        try {
            productService.save(product);
            redirectAttributes.addFlashAttribute("successMessage", "商品保存成功");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "保存失败：" + e.getMessage());
        }

        return "redirect:/admin/products";
    }

    @PostMapping("/products/{id}/toggle-status")
    @ResponseBody
    public Map<String, Object> toggleProductStatus(@PathVariable Long id,
                                                     @RequestParam Integer status,
                                                     HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return result;
        }

        try {
            Product product = productService.getById(id);
            if (product != null) {
                product.setStatus(status);
                productService.save(product);
                result.put("success", true);
            } else {
                result.put("success", false);
                result.put("message", "商品不存在");
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }

        return result;
    }

    @GetMapping("/orders")
    public String orderList(@RequestParam(value = "page", defaultValue = "1") int page,
                            @RequestParam(value = "size", defaultValue = "10") int size,
                            @RequestParam(value = "status", required = false) Integer status,
                            HttpSession session, Model model) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            return "redirect:/admin/login";
        }

        Page<Order> orders;
        if (status != null) {
            orders = orderService.findByStatus(status, page, size);
        } else {
            orders = orderService.findAllOrders(page, size);
        }

        model.addAttribute("orders", orders);
        model.addAttribute("status", status);
        model.addAttribute("currentPage", page);
        model.addAttribute("admin", admin);

        return "admin/order_list";
    }

    @GetMapping("/orders/{id}")
    public String orderDetail(@PathVariable Long id,
                              HttpSession session, Model model) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            return "redirect:/admin/login";
        }

        Map<String, Object> orderDetail = orderService.getOrderDetail(id, null);
        model.addAttribute("orderDetail", orderDetail);
        model.addAttribute("admin", admin);

        return "admin/order_detail";
    }

    @PostMapping("/orders/{id}/ship")
    @ResponseBody
    public Map<String, Object> shipOrder(@PathVariable Long id,
                                           HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return result;
        }

        try {
            boolean success = orderService.shipOrder(id);
            result.put("success", success);
            result.put("message", success ? "发货成功" : "发货失败");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }

        return result;
    }

    @GetMapping("/reviews")
    public String reviewList(@RequestParam(value = "page", defaultValue = "1") int page,
                             @RequestParam(value = "size", defaultValue = "10") int size,
                             @RequestParam(value = "status", required = false) Integer status,
                             HttpSession session, Model model) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            return "redirect:/admin/login";
        }

        Page<Review> reviews;
        if (status != null) {
            reviews = reviewService.findByStatus(status, page, size);
        } else {
            reviews = reviewService.findAllReviews(page, size);
        }

        model.addAttribute("reviews", reviews);
        model.addAttribute("status", status);
        model.addAttribute("currentPage", page);
        model.addAttribute("admin", admin);

        return "admin/review_list";
    }

    @PostMapping("/reviews/{id}/approve")
    @ResponseBody
    public Map<String, Object> approveReview(@PathVariable Long id,
                                               HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return result;
        }

        try {
            boolean success = reviewService.approveReview(id);
            result.put("success", success);
            result.put("message", success ? "审核通过" : "操作失败");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }

        return result;
    }

    @PostMapping("/reviews/{id}/reject")
    @ResponseBody
    public Map<String, Object> rejectReview(@PathVariable Long id,
                                              @RequestParam(required = false) String reply,
                                              HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return result;
        }

        try {
            boolean success = reviewService.rejectReview(id, reply);
            result.put("success", success);
            result.put("message", success ? "已拒绝" : "操作失败");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }

        return result;
    }

    @GetMapping("/categories")
    public String categoryList(HttpSession session, Model model) {
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            return "redirect:/admin/login";
        }

        model.addAttribute("categoryTree", categoryService.getCategoryTree());
        model.addAttribute("admin", admin);

        return "admin/category_list";
    }

    @PostMapping("/categories")
    @ResponseBody
    public Map<String, Object> createCategory(@ModelAttribute Category category,
                                                 HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return result;
        }

        try {
            if (categoryService.existsByNameAndParentId(category.getName(), category.getParentId())) {
                result.put("success", false);
                result.put("message", "分类名称已存在");
                return result;
            }
            
            categoryService.save(category);
            result.put("success", true);
            result.put("message", "分类创建成功");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }

        return result;
    }

    @PostMapping("/categories/{id}/delete")
    @ResponseBody
    public Map<String, Object> deleteCategory(@PathVariable Long id,
                                                 HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        Admin admin = (Admin) session.getAttribute("admin");
        if (admin == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return result;
        }

        try {
            categoryService.deleteById(id);
            result.put("success", true);
            result.put("message", "分类删除成功");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }

        return result;
    }
}
