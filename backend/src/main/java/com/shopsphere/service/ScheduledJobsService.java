package com.shopsphere.service;

import com.shopsphere.entity.Inventory;
import com.shopsphere.entity.Order;
import com.shopsphere.entity.OrderItem;
import com.shopsphere.repository.InventoryRepository;
import com.shopsphere.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ScheduledJobsService {

    private static final Logger log = LoggerFactory.getLogger(ScheduledJobsService.class);

    private final InventoryRepository inventoryRepository;
    private final OrderRepository orderRepository;

    public ScheduledJobsService(InventoryRepository inventoryRepository, OrderRepository orderRepository) {
        this.inventoryRepository = inventoryRepository;
        this.orderRepository = orderRepository;
    }

    // Runs every 30 minutes to detect low-stock products
    @Scheduled(fixedRate = 1800000)
    public void checkLowStockAlerts() {
        List<Inventory> lowStock = inventoryRepository.findLowStockItems();
        if (!lowStock.isEmpty()) {
            log.warn("[LOW STOCK ALERT] {} products are at or below threshold.", lowStock.size());
        }
    }

    // Runs every 15 minutes to cancel stale unpaid orders older than 2 hours and restore inventory
    @Scheduled(fixedRate = 900000)
    @Transactional
    public void expireUnpaidOrders() {
        LocalDateTime cutoff = LocalDateTime.now().minusHours(2);
        List<Order> stale = orderRepository.findByStatusAndPaymentStatusAndCreatedAtBefore("PENDING", "PENDING", cutoff);
        for (Order order : stale) {
            order.setStatus("CANCELLED");
            for (OrderItem item : order.getItems()) {
                inventoryRepository.incrementStockAtomically(item.getProduct().getId(), item.getQuantity());
            }
            orderRepository.save(order);
            log.info("[AUTO-EXPIRE] Cancelled unpaid order {}", order.getOrderNumber());
        }
    }
}
