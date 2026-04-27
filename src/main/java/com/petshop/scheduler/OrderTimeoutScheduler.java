package com.petshop.scheduler;

import com.petshop.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OrderTimeoutScheduler {

    private static final Logger logger = LoggerFactory.getLogger(OrderTimeoutScheduler.class);

    @Autowired
    private OrderService orderService;

    @Scheduled(fixedRate = 60000, initialDelay = 30000)
    public void cancelExpiredOrders() {
        logger.info("开始执行订单超时检查任务");
        
        try {
            int cancelledCount = orderService.cancelExpiredOrders();
            
            if (cancelledCount > 0) {
                logger.info("订单超时检查任务完成, 共取消 {} 个超时订单", cancelledCount);
            } else {
                logger.debug("订单超时检查任务完成, 无可取消的超时订单");
            }
        } catch (Exception e) {
            logger.error("订单超时检查任务执行异常", e);
        }
    }
}
