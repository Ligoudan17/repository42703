package com.petshop.controller;

import com.petshop.entity.Category;
import com.petshop.entity.Product;
import com.petshop.service.CategoryService;
import com.petshop.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Controller
@RequestMapping("/products")
public class ProductController {

    @Autowired
    private ProductService productService;

    @Autowired
    private CategoryService categoryService;

    @GetMapping
    public String list(@RequestParam(value = "categoryId", required = false) Long categoryId,
                       @RequestParam(value = "page", defaultValue = "1") int page,
                       @RequestParam(value = "size", defaultValue = "12") int size,
                       Model model) {
        Page<Product> products;
        
        if (categoryId != null) {
            List<Long> categoryIds = categoryService.getAllChildIds(categoryId);
            products = productService.findByStatus(1, page, size);
        } else {
            products = productService.findByStatus(1, page, size);
        }

        List<Map<String, Object>> categoryTree = categoryService.getCategoryTree();

        model.addAttribute("products", products);
        model.addAttribute("categoryTree", categoryTree);
        model.addAttribute("selectedCategoryId", categoryId);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", products.getTotalPages());
        model.addAttribute("totalElements", products.getTotalElements());

        return "product/list";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id,
                         @RequestParam(value = "reviewPage", defaultValue = "1") int reviewPage,
                         @RequestParam(value = "reviewSize", defaultValue = "5") int reviewSize,
                         Model model) {
        Optional<Product> productOpt = productService.findById(id);
        if (!productOpt.isPresent()) {
            return "redirect:/products";
        }

        Map<String, Object> productDetail = productService.getProductDetail(id);
        List<Map<String, Object>> categoryTree = categoryService.getCategoryTree();

        model.addAttribute("productDetail", productDetail);
        model.addAttribute("categoryTree", categoryTree);

        return "product/detail";
    }

    @GetMapping("/categories")
    @ResponseBody
    public List<Map<String, Object>> getCategories() {
        return categoryService.getCategoryTree();
    }
}
