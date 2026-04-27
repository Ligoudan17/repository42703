package com.petshop.service;

import com.petshop.entity.Cart;
import com.petshop.entity.Order;
import com.petshop.entity.OrderItem;
import com.petshop.entity.Product;
import com.petshop.repository.CartRepository;
import com.petshop.repository.OrderItemRepository;
import com.petshop.repository.OrderRepository;
import com.petshop.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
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
import java.util.stream.Collectors;

@Service
@Transactional
public class OrderService {

    private static final Logger logger = LoggerFactory.getLogger(OrderService.class);
    private static final DateTimeFormatter ORDER_NO_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    
    public static final int ORDER_STATUS_PENDING_PAYMENT = 0;
    public static final int ORDER_STATUS_PENDING_SHIPMENT = 1;
    public static final int ORDER_STATUS_SHIPPED = 2;
    public static final int ORDER_STATUS_COMPLETED = 3;
    public static final int ORDER_STATUS_CANCELLED = 4;
    public static final int ORDER_STATUS_AFTER_SALE = 5;
    
    public static final int REFUND_STATUS_NONE = 0;
    public static final int REFUND_STATUS_PROCESSING = 1;
    public static final int REFUND_STATUS_COMPLETED = 2;
    public static final int REFUND_STATUS_FAILED = 3;
    
    @Value("${order.payment.timeout.minutes:30}")
    private int paymentTimeoutMinutes = 30;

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

    public String generateOrderNo() {
        String datePart = LocalDateTime.now().format(ORDER_NO_FORMATTER);
        String randomPart = String.format("%04d", new Random().nextInt(10000));
        return "PS" + datePart + randomPart;
    }

    public LocalDateTime calculatePaymentExpireTime() {
        return LocalDateTime.now().plusMinutes(paymentTimeoutMinutes);
    }

    public boolean isOrderExpired(Order order) {
        if (order.getStatus() != ORDER_STATUS_PENDING_PAYMENT) {
            return false;
        }
        if (order.getPaymentExpireTime() == null) {
            return false;
        }
        return LocalDateTime.now().isAfter(order.getPaymentExpireTime());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Map<String, Object> createOrder(Long userId, String receiverName, String receiverPhone,
                                             String receiverAddress, String remark, Integer paymentType) {
        
        logger.info("开始创建订单, 用户ID: {}", userId);
        
        List<Cart> selectedCarts = validateAndGetSelectedCarts(userId);
        
        List<OrderItemData> itemDataList = preValidateAndCalculateAmount(selectedCarts);
        
        BigDecimal totalAmount = calculateTotalAmount(itemDataList);
        
        Order savedOrder = createOrderEntity(userId, receiverName, receiverPhone, receiverAddress, 
                remark, paymentType, totalAmount);
        
        saveOrderItems(savedOrder, itemDataList);
        
        clearSelectedCartItems(userId, selectedCarts);
        
        logger.info("订单创建成功, 订单号: {}", savedOrder.getOrderNo());
        
        return buildCreateOrderResult(savedOrder);
    }

    private List<Cart> validateAndGetSelectedCarts(Long userId) {
        List<Cart> selectedCarts = cartService.findSelectedItems(userId);
        if (selectedCarts.isEmpty()) {
            throw new OrderException("购物车为空，请先选择商品");
        }
        return selectedCarts;
    }

    private List<OrderItemData> preValidateAndCalculateAmount(List<Cart> selectedCarts) {
        List<OrderItemData> itemDataList = new ArrayList<>();
        List<Long> productIds = selectedCarts.stream()
                .map(Cart::getProductId)
                .collect(Collectors.toList());
        
        List<Product> products = productRepository.findByIdsWithPessimisticLock(productIds);
        Map<Long, Product> productMap = products.stream()
                .collect(Collectors.toMap(Product::getId, p -> p));
        
        for (Cart cart : selectedCarts) {
            Product product = productMap.get(cart.getProductId());
            if (product == null) {
                throw new OrderException("商品不存在");
            }
            
            validateProductAvailability(product, cart.getQuantity());
            
            BigDecimal unitPrice = product.getShowPrice();
            BigDecimal itemTotal = unitPrice.multiply(new BigDecimal(cart.getQuantity()));
            
            itemDataList.add(new OrderItemData(
                    cart.getProductId(),
                    product.getName(),
                    product.getMainImage(),
                    unitPrice,
                    cart.getQuantity(),
                    itemTotal
            ));
        }
        
        return itemDataList;
    }

    private void validateProductAvailability(Product product, int quantity) {
        if (product.getStatus() != 1) {
            throw new OrderException("商品【" + product.getName() + "】已下架");
        }
        if (product.getStock() < quantity) {
            throw new OrderException("商品【" + product.getName() + "】库存不足，剩余库存: " + product.getStock());
        }
    }

    private BigDecimal calculateTotalAmount(List<OrderItemData> itemDataList) {
        return itemDataList.stream()
                .map(OrderItemData::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Order createOrderEntity(Long userId, String receiverName, String receiverPhone,
                                     String receiverAddress, String remark, Integer paymentType,
                                     BigDecimal totalAmount) {
        Order order = new Order();
        order.setOrderNo(generateOrderNo());
        order.setUserId(userId);
        order.setReceiverName(receiverName);
        order.setReceiverPhone(receiverPhone);
        order.setReceiverAddress(receiverAddress);
        order.setTotalAmount(totalAmount);
        order.setPayAmount(totalAmount);
        order.setPostage(BigDecimal.ZERO);
        order.setStatus(ORDER_STATUS_PENDING_PAYMENT);
        order.setPaymentType(paymentType != null ? paymentType : 1);
        order.setRemark(remark);
        order.setPaymentExpireTime(calculatePaymentExpireTime());
        order.setRefundStatus(REFUND_STATUS_NONE);
        
        return orderRepository.save(order);
    }

    private void saveOrderItems(Order order, List<OrderItemData> itemDataList) {
        for (OrderItemData data : itemDataList) {
            OrderItem item = new OrderItem();
            item.setOrderId(order.getId());
            item.setOrderNo(order.getOrderNo());
            item.setProductId(data.getProductId());
            item.setProductName(data.getProductName());
            item.setProductImage(data.getProductImage());
            item.setCurrentUnitPrice(data.getUnitPrice());
            item.setQuantity(data.getQuantity());
            item.setTotalAmount(data.getTotalAmount());
            orderItemRepository.save(item);
        }
    }

    private void clearSelectedCartItems(Long userId, List<Cart> selectedCarts) {
        for (Cart cart : selectedCarts) {
            cartRepository.delete(cart);
        }
    }

    private Map<String, Object> buildCreateOrderResult(Order order) {
        Map<String, Object> result = new HashMap<>();
        result.put("orderId", order.getId());
        result.put("orderNo", order.getOrderNo());
        result.put("totalAmount", order.getTotalAmount());
        result.put("paymentExpireTime", order.getPaymentExpireTime());
        return result;
    }

    @Transactional
    public boolean payOrder(Long orderId, Long userId) {
        logger.info("开始支付订单, 订单ID: {}, 用户ID: {}", orderId, userId);
        
        Optional<Order> orderOpt = orderRepository.findById(orderId);
        if (!orderOpt.isPresent()) {
            logger.warn("订单不存在, 订单ID: {}", orderId);
            return false;
        }
        
        Order order = orderOpt.get();
        
        if (!order.getUserId().equals(userId)) {
            logger.warn("订单所属用户不匹配, 订单用户ID: {}, 操作用户ID: {}", order.getUserId(), userId);
            return false;
        }
        
        if (order.getStatus() != ORDER_STATUS_PENDING_PAYMENT) {
            logger.warn("订单状态不是待付款, 当前状态: {}", order.getStatus());
            return false;
        }
        
        if (isOrderExpired(order)) {
            logger.warn("订单已过期, 订单ID: {}, 过期时间: {}", orderId, order.getPaymentExpireTime());
            cancelExpiredOrder(order);
            throw new OrderException("订单已过期，请重新下单");
        }
        
        List<OrderItem> items = orderItemRepository.findByOrderId(orderId);
        
        for (OrderItem item : items) {
            int updateCount = productRepository.decreaseStockAndIncreaseSales(
                    item.getProductId(), item.getQuantity()
            );
            
            if (updateCount == 0) {
                logger.error("库存扣减失败, 商品ID: {}, 数量: {}", item.getProductId(), item.getQuantity());
                throw new OrderException("商品【" + item.getProductName() + "】库存不足，支付失败");
            }
            
            logger.info("库存扣减成功, 商品ID: {}, 数量: {}", item.getProductId(), item.getQuantity());
        }
        
        order.setStatus(ORDER_STATUS_PENDING_SHIPMENT);
        order.setPaymentTime(LocalDateTime.now());
        orderRepository.save(order);
        
        logger.info("订单支付成功, 订单ID: {}", orderId);
        return true;
    }

    @Transactional
    public void cancelExpiredOrder(Order order) {
        order.setStatus(ORDER_STATUS_CANCELLED);
        order.setCancelTime(LocalDateTime.now());
        orderRepository.save(order);
        logger.info("订单已超时取消, 订单ID: {}", order.getId());
    }

    @Transactional
    public boolean cancelOrder(Long orderId, Long userId, String cancelReason) {
        logger.info("开始取消订单, 订单ID: {}, 用户ID: {}", orderId, userId);
        
        Optional<Order> orderOpt = orderRepository.findById(orderId);
        if (!orderOpt.isPresent()) {
            return false;
        }
        
        Order order = orderOpt.get();
        
        if (!order.getUserId().equals(userId)) {
            return false;
        }
        
        if (order.getStatus() == ORDER_STATUS_PENDING_PAYMENT) {
            return cancelPendingPaymentOrder(order, cancelReason);
        } else if (order.getStatus() == ORDER_STATUS_PENDING_SHIPMENT) {
            return cancelPaidOrder(order, cancelReason);
        }
        
        logger.warn("无法取消订单, 当前状态不允许取消, 状态: {}", order.getStatus());
        return false;
    }

    private boolean cancelPendingPaymentOrder(Order order, String cancelReason) {
        order.setStatus(ORDER_STATUS_CANCELLED);
        order.setCancelTime(LocalDateTime.now());
        order.setRefundReason(cancelReason);
        orderRepository.save(order);
        
        logger.info("待付款订单已取消, 订单ID: {}", order.getId());
        return true;
    }

    private boolean cancelPaidOrder(Order order, String cancelReason) {
        logger.info("取消已支付订单, 订单ID: {}", order.getId());
        
        List<OrderItem> items = orderItemRepository.findByOrderId(order.getId());
        
        for (OrderItem item : items) {
            int updateCount = productRepository.increaseStockAndDecreaseSales(
                    item.getProductId(), item.getQuantity()
            );
            
            if (updateCount == 0) {
                logger.warn("库存恢复失败（可能是因为销量不足）, 商品ID: {}", item.getProductId());
                productRepository.increaseStock(item.getProductId(), item.getQuantity());
            }
        }
        
        order.setStatus(ORDER_STATUS_CANCELLED);
        order.setCancelTime(LocalDateTime.now());
        order.setRefundStatus(REFUND_STATUS_PROCESSING);
        order.setRefundAmount(order.getPayAmount());
        order.setRefundTime(LocalDateTime.now());
        order.setRefundReason(cancelReason != null ? cancelReason : "用户主动取消订单");
        
        orderRepository.save(order);
        
        processRefund(order);
        
        logger.info("已支付订单已取消并发起退款, 订单ID: {}, 退款金额: {}", order.getId(), order.getRefundAmount());
        return true;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    protected void processRefund(Order order) {
        logger.info("处理退款, 订单ID: {}, 金额: {}", order.getId(), order.getRefundAmount());
        
        try {
            boolean refundSuccess = simulatePaymentGatewayRefund(order);
            
            if (refundSuccess) {
                order.setRefundStatus(REFUND_STATUS_COMPLETED);
                order.setRefundTime(LocalDateTime.now());
                orderRepository.save(order);
                logger.info("退款成功, 订单ID: {}", order.getId());
            } else {
                order.setRefundStatus(REFUND_STATUS_FAILED);
                order.setRefundReason(order.getRefundReason() + " [退款失败]");
                orderRepository.save(order);
                logger.error("退款失败, 订单ID: {}", order.getId());
            }
        } catch (Exception e) {
            logger.error("退款处理异常, 订单ID: {}", order.getId(), e);
            order.setRefundStatus(REFUND_STATUS_FAILED);
            order.setRefundReason(order.getRefundReason() + " [退款异常: " + e.getMessage() + "]");
            orderRepository.save(order);
        }
    }

    protected boolean simulatePaymentGatewayRefund(Order order) {
        try {
            Thread.sleep(100);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    public boolean cancelOrder(Long orderId, Long userId) {
        return cancelOrder(orderId, userId, null);
    }

    public boolean confirmReceive(Long orderId, Long userId) {
        Optional<Order> orderOpt = orderRepository.findById(orderId);
        if (!orderOpt.isPresent()) {
            return false;
        }
        
        Order order = orderOpt.get();
        if (!order.getUserId().equals(userId) || order.getStatus() != ORDER_STATUS_SHIPPED) {
            return false;
        }
        
        order.setStatus(ORDER_STATUS_COMPLETED);
        order.setReceiveTime(LocalDateTime.now());
        orderRepository.save(order);
        
        logger.info("确认收货成功, 订单ID: {}", orderId);
        return true;
    }

    public boolean shipOrder(Long orderId) {
        Optional<Order> orderOpt = orderRepository.findById(orderId);
        if (!orderOpt.isPresent()) {
            return false;
        }
        
        Order order = orderOpt.get();
        if (order.getStatus() != ORDER_STATUS_PENDING_SHIPMENT) {
            return false;
        }
        
        order.setStatus(ORDER_STATUS_SHIPPED);
        order.setSendTime(LocalDateTime.now());
        orderRepository.save(order);
        
        logger.info("订单已发货, 订单ID: {}", orderId);
        return true;
    }

    @Transactional(readOnly = true)
    public Optional<Order> findById(Long id) {
        return orderRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public Optional<Order> findByOrderNo(String orderNo) {
        return orderRepository.findByOrderNo(orderNo);
    }

    @Transactional(readOnly = true)
    public Page<Order> findByUserId(Long userId, int page, int size) {
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "createTime"));
        return orderRepository.findByUserIdOrderByCreateTimeDesc(userId, pageable);
    }

    @Transactional(readOnly = true)
    public Page<Order> findByUserIdAndStatus(Long userId, Integer status, int page, int size) {
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "createTime"));
        return orderRepository.findByUserIdAndStatusOrderByCreateTimeDesc(userId, status, pageable);
    }

    @Transactional(readOnly = true)
    public List<OrderItem> findOrderItems(Long orderId) {
        return orderItemRepository.findByOrderId(orderId);
    }

    @Transactional(readOnly = true)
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
        
        if (order.getStatus() == ORDER_STATUS_PENDING_PAYMENT) {
            result.put("isExpired", isOrderExpired(order));
            result.put("paymentExpireTime", order.getPaymentExpireTime());
        }
        
        return result;
    }

    @Transactional(readOnly = true)
    public Page<Order> findAllOrders(int page, int size) {
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "createTime"));
        return orderRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Page<Order> findByStatus(Integer status, int page, int size) {
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "createTime"));
        return orderRepository.findByUserIdAndStatusOrderByCreateTimeDesc(0L, status, pageable);
    }

    @Transactional(readOnly = true)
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
        
        stats.put("pendingPayment", orderRepository.countByStatus(ORDER_STATUS_PENDING_PAYMENT));
        stats.put("pendingShipment", orderRepository.countByStatus(ORDER_STATUS_PENDING_SHIPMENT));
        stats.put("pendingReceive", orderRepository.countByStatus(ORDER_STATUS_SHIPPED));
        stats.put("completed", orderRepository.countByStatus(ORDER_STATUS_COMPLETED));
        
        stats.put("paymentTimeoutMinutes", paymentTimeoutMinutes);
        
        return stats;
    }

    @Transactional
    public int cancelExpiredOrders() {
        LocalDateTime now = LocalDateTime.now();
        List<Order> expiredOrders = orderRepository.findByStatusAndCreateTimeBefore(
                ORDER_STATUS_PENDING_PAYMENT, 
                now.minusMinutes(paymentTimeoutMinutes)
        );
        
        int cancelledCount = 0;
        for (Order order : expiredOrders) {
            if (order.getPaymentExpireTime() == null || now.isAfter(order.getPaymentExpireTime())) {
                try {
                    cancelExpiredOrder(order);
                    cancelledCount++;
                    logger.info("定时任务取消超时订单, 订单ID: {}", order.getId());
                } catch (Exception e) {
                    logger.error("取消超时订单失败, 订单ID: {}", order.getId(), e);
                }
            }
        }
        
        if (cancelledCount > 0) {
            logger.info("定时任务完成, 共取消 {} 个超时订单", cancelledCount);
        }
        
        return cancelledCount;
    }

    public static class OrderItemData {
        private final Long productId;
        private final String productName;
        private final String productImage;
        private final BigDecimal unitPrice;
        private final int quantity;
        private final BigDecimal totalAmount;

        public OrderItemData(Long productId, String productName, String productImage,
                             BigDecimal unitPrice, int quantity, BigDecimal totalAmount) {
            this.productId = productId;
            this.productName = productName;
            this.productImage = productImage;
            this.unitPrice = unitPrice;
            this.quantity = quantity;
            this.totalAmount = totalAmount;
        }

        public Long getProductId() { return productId; }
        public String getProductName() { return productName; }
        public String getProductImage() { return productImage; }
        public BigDecimal getUnitPrice() { return unitPrice; }
        public int getQuantity() { return quantity; }
        public BigDecimal getTotalAmount() { return totalAmount; }
    }

    public static class OrderException extends RuntimeException {
        public OrderException(String message) {
            super(message);
        }
    }
}
