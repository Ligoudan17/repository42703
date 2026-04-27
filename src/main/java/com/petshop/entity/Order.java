package com.petshop.entity;

import lombok.Data;

import javax.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_no", unique = true, nullable = false)
    private String orderNo;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "receiver_name", nullable = false)
    private String receiverName;

    @Column(name = "receiver_phone", nullable = false)
    private String receiverPhone;

    @Column(name = "receiver_address", nullable = false)
    private String receiverAddress;

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "pay_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal payAmount;

    @Column(precision = 10, scale = 2)
    private BigDecimal postage = BigDecimal.ZERO;

    @Column(columnDefinition = "int default 0")
    private Integer status = 0;

    @Column(name = "payment_type", columnDefinition = "int default 1")
    private Integer paymentType = 1;

    @Column(name = "payment_time")
    private LocalDateTime paymentTime;

    @Column(name = "send_time")
    private LocalDateTime sendTime;

    @Column(name = "receive_time")
    private LocalDateTime receiveTime;

    @Column(name = "cancel_time")
    private LocalDateTime cancelTime;

    @Column(name = "payment_expire_time")
    private LocalDateTime paymentExpireTime;

    @Column(name = "refund_time")
    private LocalDateTime refundTime;

    @Column(name = "refund_amount", precision = 10, scale = 2)
    private BigDecimal refundAmount;

    @Column(name = "refund_status", columnDefinition = "int default 0")
    private Integer refundStatus = 0;

    @Column(name = "refund_reason", columnDefinition = "TEXT")
    private String refundReason;

    private String remark;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    @PrePersist
    protected void onCreate() {
        createTime = LocalDateTime.now();
        updateTime = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updateTime = LocalDateTime.now();
    }

    public String getStatusDesc() {
        switch (status) {
            case 0: return "待付款";
            case 1: return "待发货";
            case 2: return "待收货";
            case 3: return "已完成";
            case 4: return "已取消";
            case 5: return "售后中";
            default: return "未知状态";
        }
    }

    public String getPaymentTypeDesc() {
        switch (paymentType) {
            case 1: return "支付宝";
            case 2: return "微信支付";
            case 3: return "银行卡";
            default: return "其他";
        }
    }
}
