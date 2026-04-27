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
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private CartService cartService;

    @GetMapping("/login")
    public String loginPage(@RequestParam(value = "error", required = false) String error,
                            @RequestParam(value = "logout", required = false) String logout,
                            Model model) {
        if (error != null) {
            model.addAttribute("errorMessage", "用户名或密码错误");
        }
        if (logout != null) {
            model.addAttribute("successMessage", "已成功退出登录");
        }
        model.addAttribute("categoryTree", categoryService.getCategoryTree());
        return "user/login";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("categoryTree", categoryService.getCategoryTree());
        return "user/register";
    }

    @PostMapping("/register")
    public String register(@ModelAttribute User user,
                           @RequestParam String confirmPassword,
                           RedirectAttributes redirectAttributes) {
        try {
            if (!user.getPassword().equals(confirmPassword)) {
                redirectAttributes.addFlashAttribute("errorMessage", "两次密码输入不一致");
                return "redirect:/register";
            }
            
            if (userService.existsByUsername(user.getUsername())) {
                redirectAttributes.addFlashAttribute("errorMessage", "用户名已存在");
                return "redirect:/register";
            }
            
            if (userService.existsByEmail(user.getEmail())) {
                redirectAttributes.addFlashAttribute("errorMessage", "邮箱已被注册");
                return "redirect:/register";
            }
            
            userService.register(user);
            redirectAttributes.addFlashAttribute("successMessage", "注册成功，请登录");
            return "redirect:/login";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "注册失败：" + e.getMessage());
            return "redirect:/register";
        }
    }

    @GetMapping("/profile")
    public String profilePage(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        if (userDetails == null) {
            return "redirect:/login";
        }

        User user = userService.findByUsername(userDetails.getUsername()).orElse(null);
        if (user == null) {
            return "redirect:/login";
        }

        model.addAttribute("user", user);
        model.addAttribute("categoryTree", categoryService.getCategoryTree());
        model.addAttribute("cartCount", cartService.getCartCount(user.getId()));

        return "user/profile";
    }

    @PostMapping("/profile/update")
    public String updateProfile(@AuthenticationPrincipal UserDetails userDetails,
                                 @ModelAttribute User updatedUser,
                                 RedirectAttributes redirectAttributes) {
        if (userDetails == null) {
            return "redirect:/login";
        }

        try {
            User user = userService.findByUsername(userDetails.getUsername()).orElse(null);
            if (user == null) {
                return "redirect:/login";
            }

            user.setRealName(updatedUser.getRealName());
            user.setPhone(updatedUser.getPhone());
            user.setEmail(updatedUser.getEmail());
            user.setAddress(updatedUser.getAddress());

            userService.update(user);
            redirectAttributes.addFlashAttribute("successMessage", "个人信息更新成功");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "更新失败：" + e.getMessage());
        }

        return "redirect:/profile";
    }

    @PostMapping("/profile/change-password")
    @ResponseBody
    public Map<String, Object> changePassword(@AuthenticationPrincipal UserDetails userDetails,
                                                @RequestParam String oldPassword,
                                                @RequestParam String newPassword,
                                                @RequestParam String confirmPassword) {
        Map<String, Object> result = new HashMap<>();
        
        if (userDetails == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return result;
        }

        try {
            if (!newPassword.equals(confirmPassword)) {
                result.put("success", false);
                result.put("message", "两次密码输入不一致");
                return result;
            }

            User user = userService.findByUsername(userDetails.getUsername()).orElse(null);
            if (user == null) {
                result.put("success", false);
                result.put("message", "用户不存在");
                return result;
            }

            boolean success = userService.updatePassword(user.getId(), oldPassword, newPassword);
            if (success) {
                result.put("success", true);
                result.put("message", "密码修改成功");
            } else {
                result.put("success", false);
                result.put("message", "原密码错误");
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }

        return result;
    }

    @GetMapping("/check-username")
    @ResponseBody
    public Map<String, Object> checkUsername(@RequestParam String username) {
        Map<String, Object> result = new HashMap<>();
        result.put("exists", userService.existsByUsername(username));
        return result;
    }

    @GetMapping("/check-email")
    @ResponseBody
    public Map<String, Object> checkEmail(@RequestParam String email) {
        Map<String, Object> result = new HashMap<>();
        result.put("exists", userService.existsByEmail(email));
        return result;
    }
}
