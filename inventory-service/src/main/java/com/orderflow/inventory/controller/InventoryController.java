package com.orderflow.inventory.controller;

import com.orderflow.inventory.entity.InventoryItem;
import com.orderflow.inventory.service.InventoryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    public List<Map<String, Object>> findAll() {
        return inventoryService.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    private Map<String, Object> toResponse(InventoryItem item) {
        return Map.of("sku", item.getSku(), "availableQuantity", item.getAvailableQuantity());
    }
}
