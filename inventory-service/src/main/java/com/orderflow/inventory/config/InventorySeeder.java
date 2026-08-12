package com.orderflow.inventory.config;

import com.orderflow.inventory.entity.InventoryItem;
import com.orderflow.inventory.repository.InventoryItemRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/** Puts some stock on the shelves so there is something to reserve. */
@Component
public class InventorySeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(InventorySeeder.class);

    private final InventoryItemRepository items;

    public InventorySeeder(InventoryItemRepository items) {
        this.items = items;
    }

    @Override
    public void run(String... args) {
        if (items.count() > 0) {
            return;
        }
        items.saveAll(List.of(
                new InventoryItem("KEYBOARD", 10),
                new InventoryItem("MONITOR", 4),
                new InventoryItem("MOUSE", 25),
                new InventoryItem("LAPTOP-STAND", 2)
        ));
        log.info("Seeded {} inventory items", items.count());
    }
}
