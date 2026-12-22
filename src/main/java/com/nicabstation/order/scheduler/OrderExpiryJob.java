package com.nicabstation.order.scheduler;

import com.nicabstation.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderExpiryJob {

    @Autowired
    OrderRepository orderRepository;

    @Scheduled(fixedDelay = 30_000)
    public void releaseExpiredOrders() {

        int released = orderRepository.expireOrders();

        if (released > 0) {
            log.info(
                    "Released {} expired inventory units",
                    released
            );
        }
    }
}