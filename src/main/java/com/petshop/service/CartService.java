package com.petshop.service;

import com.petshop.entity.Cart;
import com.petshop.entity.Product;
import com.petshop.repository.CartRepository;
import com.petshop.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional
public class CartService {

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private ProductRepository productRepository;

    public List<Map<String, Object>> getCartItems(Long userId) {
        List<Cart> carts = cartRepository.findByUserIdOrderByCreateTimeDesc(userId);
        List<Map<String, Object>> result = new ArrayList<>();
        
        for (Cart cart : carts) {
            Optional<Product> productOpt = productRepository.findById(cart.getProductId());
            if (productOpt.isPresent()) {
                Product product = productOpt.get();
                Map<String, Object> item = new HashMap<>();
                item.put("id", cart.getId());
                item.put("productId", product.getId());
                item.put("name", product.getName());
                item.put("mainImage", product.getMainImage());
                item.put("price", product.getShowPrice());
                item.put("originalPrice", product.getPrice());
                item.put("promotionPrice", product.getPromotionPrice());
                item.put("quantity", cart.getQuantity());
                item.put("selected", cart.getSelected());
                item.put("stock", product.getStock());
                item.put("productStatus", product.getStatus());
                
                BigDecimal subtotal = product.getShowPrice().multiply(new BigDecimal(cart.getQuantity()));
                item.put("subtotal", subtotal);
                
                result.add(item);
            }
        }
        
        return result;
    }

    public Map<String, Object> getCartSummary(Long userId) {
        List<Map<String, Object>> items = getCartItems(userId);
        Map<String, Object> summary = new HashMap<>();
        
        int totalQuantity = 0;
        BigDecimal totalAmount = BigDecimal.ZERO;
        int selectedCount = 0;
        BigDecimal selectedAmount = BigDecimal.ZERO;
        
        for (Map<String, Object> item : items) {
            int qty = (Integer) item.get("quantity");
            BigDecimal price = (BigDecimal) item.get("price");
            BigDecimal subtotal = price.multiply(new BigDecimal(qty));
            
            totalQuantity += qty;
            totalAmount = totalAmount.add(subtotal);
            
            if ((Integer) item.get("selected") == 1) {
                selectedCount += qty;
                selectedAmount = selectedAmount.add(subtotal);
            }
        }
        
        summary.put("items", items);
        summary.put("totalQuantity", totalQuantity);
        summary.put("totalAmount", totalAmount);
        summary.put("selectedCount", selectedCount);
        summary.put("selectedAmount", selectedAmount);
        
        return summary;
    }

    public Cart addToCart(Long userId, Long productId, int quantity) {
        Optional<Product> productOpt = productRepository.findById(productId);
        if (!productOpt.isPresent()) {
            throw new RuntimeException("商品不存在");
        }
        
        Product product = productOpt.get();
        if (product.getStatus() != 1) {
            throw new RuntimeException("商品已下架");
        }
        
        if (product.getStock() < quantity) {
            throw new RuntimeException("库存不足");
        }
        
        Optional<Cart> existingCart = cartRepository.findByUserIdAndProductId(userId, productId);
        if (existingCart.isPresent()) {
            Cart cart = existingCart.get();
            int newQty = cart.getQuantity() + quantity;
            if (product.getStock() < newQty) {
                throw new RuntimeException("库存不足");
            }
            cart.setQuantity(newQty);
            return cartRepository.save(cart);
        } else {
            Cart cart = new Cart();
            cart.setUserId(userId);
            cart.setProductId(productId);
            cart.setQuantity(quantity);
            cart.setSelected(1);
            return cartRepository.save(cart);
        }
    }

    public Cart updateQuantity(Long userId, Long cartId, int quantity) {
        Optional<Cart> cartOpt = cartRepository.findById(cartId);
        if (!cartOpt.isPresent()) {
            throw new RuntimeException("购物车项不存在");
        }
        
        Cart cart = cartOpt.get();
        if (!cart.getUserId().equals(userId)) {
            throw new RuntimeException("无权操作");
        }
        
        Optional<Product> productOpt = productRepository.findById(cart.getProductId());
        if (!productOpt.isPresent()) {
            throw new RuntimeException("商品不存在");
        }
        
        Product product = productOpt.get();
        if (product.getStock() < quantity) {
            throw new RuntimeException("库存不足");
        }
        
        cart.setQuantity(quantity);
        return cartRepository.save(cart);
    }

    public void updateSelected(Long userId, Long cartId, Integer selected) {
        Optional<Cart> cartOpt = cartRepository.findById(cartId);
        if (cartOpt.isPresent() && cartOpt.get().getUserId().equals(userId)) {
            Cart cart = cartOpt.get();
            cart.setSelected(selected);
            cartRepository.save(cart);
        }
    }

    public void deleteFromCart(Long userId, Long cartId) {
        Optional<Cart> cartOpt = cartRepository.findById(cartId);
        if (cartOpt.isPresent() && cartOpt.get().getUserId().equals(userId)) {
            cartRepository.deleteById(cartId);
        }
    }

    public void clearCart(Long userId) {
        cartRepository.deleteByUserId(userId);
    }

    public int getCartCount(Long userId) {
        return cartRepository.countByUserId(userId);
    }

    public List<Cart> findSelectedItems(Long userId) {
        List<Cart> all = cartRepository.findByUserIdOrderByCreateTimeDesc(userId);
        List<Cart> selected = new ArrayList<>();
        for (Cart cart : all) {
            if (cart.getSelected() == 1) {
                selected.add(cart);
            }
        }
        return selected;
    }
}
