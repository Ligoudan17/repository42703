package com.petshop.controller;

import com.petshop.entity.Product;
import com.petshop.service.CategoryService;
import com.petshop.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/")
public class HomeController {

    @Autowired
    private ProductService productService;

    @Autowired
    private CategoryService categoryService;

    @GetMapping
    public String index(Model model) {
        List<Product> hotProducts = productService.findHotProducts();
        List<Product> newProducts = productService.findNewProducts();
        List<Product> topSales = productService.findTopSales();
        List<Map<String, Object>> categoryTree = categoryService.getCategoryTree();

        model.addAttribute("hotProducts", hotProducts);
        model.addAttribute("newProducts", newProducts);
        model.addAttribute("topSales", topSales);
        model.addAttribute("categoryTree", categoryTree);

        return "index";
    }

    @GetMapping("/search")
    public String search(@RequestParam(value = "keyword", required = false) String keyword,
                         @RequestParam(value = "page", defaultValue = "1") int page,
                         @RequestParam(value = "size", defaultValue = "12") int size,
                         Model model) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return "redirect:/";
        }

        var products = productService.search(keyword.trim(), page, size);
        List<Map<String, Object>> categoryTree = categoryService.getCategoryTree();

        model.addAttribute("products", products);
        model.addAttribute("keyword", keyword);
        model.addAttribute("categoryTree", categoryTree);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", products.getTotalPages());
        model.addAttribute("totalElements", products.getTotalElements());

        return "product/list";
    }
}
