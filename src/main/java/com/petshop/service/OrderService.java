package com.petshop.service;

import com.petshop.entity.Cart;
import com.petshop.entity.Order;
import com.petshop.entity.OrderItem;
import com.petshop.entity.Product;
import com.petshop.repository.CartRepository;
import com.petshop.repository.OrderItemRepository;
import com.petshop.repository.OrderRepository;
import com.petshop.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

@Service
@Transactional
public class OrderService {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CartService cartService;

    private static final DateTimeFormatter ORDER_NO_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    public String generateOrderNo() {
        String datePart = LocalDateTime.now().format(ORDER_NO_FORMATTER);
        String randomPart = String.format("%04d", new Random().nextInt(10000));
        return "PS" + datePart + randomPart;
    }

    public Map<String, Object> createOrder(Long userId, String receiverName, String receiverPhone, 
                                             String receiverAddress, String remark, Integer paymentType) {
        List<Cart> selectedCarts = cartService.findSelectedItems(userId);
        if (selectedCarts.isEmpty()) {
            throw new RuntimeException("购物车为空，请先选择商品");
        }

        BigDecimal totalAmount = BigDecimal.ZERO;
        List<OrderItem> orderItems = new ArrayList<>();
        List<Long> productIds = new ArrayList<>();

        for (Cart cart : selectedCarts) {
            Optional<Product> productOpt = productRepository.findById(cart.getProductId());
            if (!productOpt.isPresent()) {
                throw new RuntimeException("商品不存在");
            }
            Product product = productOpt.get();
            
            if (product.getStatus() != 1) {
                throw new RuntimeException("商品【" + product.getName() + "】已下架");
            }
            if (product.getStock() < cart.getQuantity()) {
                throw new RuntimeException("商品【" + product.getName() + "】库存不足");
            }

            BigDecimal unitPrice = product.getShowPrice();
            BigDecimal itemTotal = unitPrice.multiply(new BigDecimal(cart.getQuantity()));
            totalAmount = totalAmount.add(itemTotal);

            OrderItem orderItem = new OrderItem();
            orderItem.setProductId(product.getId());
            orderItem.setProductName(product.getName());
            orderItem.setProductImage(product.getMainImage());
            orderItem.setCurrentUnitPrice(unitPrice);
            orderItem.setQuantity(cart.getQuantity());
            orderItem.setTotalAmount(itemTotal);
            orderItems.add(orderItem);
            productIds.add(product.getId());
        }

        Order order = new Order();
        order.setOrderNo(generateOrderNo());
        order.setUserId(userId);
        order.setReceiverName(receiverName);
        order.setReceiverPhone(receiverPhone);
        order.setReceiverAddress(receiverAddress);
        order.setTotalAmount(totalAmount);
        order.setPayAmount(totalAmount);
        order.setPostage(BigDecimal.ZERO);
        order.setStatus(0);
        order.setPaymentType(paymentType != null ? paymentType : 1);
        order.setRemark(remark);
        Order savedOrder = orderRepository.save(order);

        for (OrderItem item : orderItems) {
            item.setOrderId(savedOrder.getId());
            item.setOrderNo(savedOrder.getOrderNo());
            orderItemRepository.save(item);
        }

        for (Cart cart : selectedCarts) {
            cartRepository.delete(cart);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("orderId", savedOrder.getId());
        result.put("orderNo", savedOrder.getOrderNo());
        result.put("totalAmount", savedOrder.getTotalAmount());
        return result;
    }

    public Optional<Order> findById(Long id) {
        return orderRepository.findById(id);
    }

    public Optional<Order> findByOrderNo(String orderNo) {
        return orderRepository.findByOrderNo(orderNo);
    }

    public Page<Order> findByUserId(Long userId, int page, int size) {
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "createTime"));
        return orderRepository.findByUserIdOrderByCreateTimeDesc(userId, pageable);
    }

    public Page<Order> findByUserIdAndStatus(Long userId, Integer status, int page, int size) {
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "createTime"));
        return orderRepository.findByUserIdAndStatusOrderByCreateTimeDesc(userId, status, pageable);
    }

    public List<OrderItem> findOrderItems(Long orderId) {
        return orderItemRepository.findByOrderId(orderId);
    }

    public Map<String, Object> getOrderDetail(Long orderId, Long userId) {
        Optional<Order> orderOpt = orderRepository.findById(orderId);
        if (!orderOpt.isPresent()) {
            return null;
        }
        
        Order order = orderOpt.get();
        if (userId != null && !order.getUserId().equals(userId)) {
            return null;
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("order", order);
        result.put("items", orderItemRepository.findByOrderId(orderId));
        return result;
    }

    public boolean payOrder(Long orderId, Long userId) {
        Optional<Order> orderOpt = orderRepository.findById(orderId);
        if (!orderOpt.isPresent()) {
            return false;
        }
        
        Order order = orderOpt.get();
        if (!order.getUserId().equals(userId) || order.getStatus() != 0) {
            return false;
        }

        List<OrderItem> items = orderItemRepository.findByOrderId(orderId);
        for (OrderItem item : items) {
            Optional<Product> productOpt = productRepository.findById(item.getProductId());
            if (productOpt.isPresent()) {
                Product product = productOpt.get();
                if (product.getStock() < item.getQuantity()) {
                    throw new RuntimeException("商品【" + product.getName() + "】库存不足");
                }
                product.setStock(product.getStock() - item.getQuantity());
                product.setSales(product.getSales() + item.getQuantity());
                productRepository.save(product);
            }
        }

        order.setStatus(1);
        order.setPaymentTime(LocalDateTime.now());
        orderRepository.save(order);
        return true;
    }

    public boolean cancelOrder(Long orderId, Long userId) {
        Optional<Order> orderOpt = orderRepository.findById(orderId);
        if (!orderOpt.isPresent()) {
            return false;
        }
        
        Order order = orderOpt.get();
        if (!order.getUserId().equals(userId)) {
            return false;
        }
        
        if (order.getStatus() == 0 || order.getStatus() == 1) {
            if (order.getStatus() == 1) {
                List<OrderItem> items = orderItemRepository.findByOrderId(orderId);
                for (OrderItem item : items) {
                    Optional<Product> productOpt = productRepository.findById(item.getProductId());
                    if (productOpt.isPresent()) {
                        Product product = productOpt.get();
                        product.setStock(product.getStock() + item.getQuantity());
                        product.setSales(product.getSales() - item.getQuantity());
                        productRepository.save(product);
                    }
                }
            }
            
            order.setStatus(4);
            order.setCancelTime(LocalDateTime.now());
            orderRepository.save(order);
            return true;
        }
        
        return false;
    }

    public boolean confirmReceive(Long orderId, Long userId) {
        Optional<Order> orderOpt = orderRepository.findById(orderId);
        if (!orderOpt.isPresent()) {
            return false;
        }
        
        Order order = orderOpt.get();
        if (!order.getUserId().equals(userId) || order.getStatus() != 2) {
            return false;
        }
        
        order.setStatus(3);
        order.setReceiveTime(LocalDateTime.now());
        orderRepository.save(order);
        return true;
    }

    public boolean shipOrder(Long orderId) {
        Optional<Order> orderOpt = orderRepository.findById(orderId);
        if (!orderOpt.isPresent()) {
            return false;
        }
        
        Order order = orderOpt.get();
        if (order.getStatus() != 1) {
            return false;
        }
        
        order.setStatus(2);
        order.setSendTime(LocalDateTime.now());
        orderRepository.save(order);
        return true;
    }

    public Page<Order> findAllOrders(int page, int size) {
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "createTime"));
        return orderRepository.findAll(pageable);
    }

    public Map<String, Object> getSalesStatistics() {
        Map<String, Object> stats = new HashMap<>();
        
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime todayStart = now.toLocalDate().atStartOfDay();
        LocalDateTime weekStart = now.minusWeeks(1).toLocalDate().atStartOfDay();
        LocalDateTime monthStart = now.minusMonths(1).toLocalDate().atStartOfDay();
        
        stats.put("totalSales", orderRepository.calculateTotalSales());
        stats.put("todaySales", orderRepository.calculateSalesBetween(todayStart, now));
        stats.put("weekSales", orderRepository.calculateSalesBetween(weekStart, now));
        stats.put("monthSales", orderRepository.calculateSalesBetween(monthStart, now));
        
        stats.put("todayOrders", orderRepository.countOrdersBetween(todayStart, now));
        stats.put("weekOrders", orderRepository.countOrdersBetween(weekStart, now));
        stats.put("monthOrders", orderRepository.countOrdersBetween(monthStart, now));
        
        stats.put("pendingPayment", orderRepository.countByStatus(0));
        stats.put("pendingShipment", orderRepository.countByStatus(1));
        stats.put("pendingReceive", orderRepository.countByStatus(2));
        stats.put("completed", orderRepository.countByStatus(3));
        
        return stats;
    }
}
