package com.esprit.awd.orderinventory.service;

import com.esprit.awd.orderinventory.dto.*;
import com.esprit.awd.orderinventory.event.OrderEventPublisher;
import com.esprit.awd.orderinventory.event.ProductCreatedPayload;
import com.esprit.awd.orderinventory.exception.DuplicateResourceException;
import com.esprit.awd.orderinventory.exception.InsufficientStockException;
import com.esprit.awd.orderinventory.exception.ResourceNotFoundException;
import com.esprit.awd.orderinventory.model.Inventory;
import com.esprit.awd.orderinventory.model.MovementType;
import com.esprit.awd.orderinventory.model.StockMovement;
import com.esprit.awd.orderinventory.repository.InventoryRepository;
import com.esprit.awd.orderinventory.repository.StockMovementRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final StockMovementRepository stockMovementRepository;
    private final OrderEventPublisher eventPublisher;
    private final OrderInventoryMapper mapper;

    public InventoryService(InventoryRepository inventoryRepository,
                            StockMovementRepository stockMovementRepository,
                            OrderEventPublisher eventPublisher,
                            OrderInventoryMapper mapper) {
        this.inventoryRepository = inventoryRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.eventPublisher = eventPublisher;
        this.mapper = mapper;
    }

    @Transactional
    public InventoryResponse createInventory(CreateInventoryRequest request) {
        if (inventoryRepository.existsByProductId(request.getProductId())) {
            throw new DuplicateResourceException("Un stock existe deja pour le produit " + request.getProductId());
        }

        Inventory inventory = new Inventory(
                request.getProductId(),
                request.getStoreId(),
                request.getQuantityAvailable(),
                request.getMinimumQuantity(),
                request.getUnitPrice()
        );
        inventory.setSku(request.getSku());

        Inventory saved = inventoryRepository.save(inventory);
        recordAndSaveMovement(
                saved,
                MovementType.IN,
                saved.getQuantityAvailable(),
                0,
                saved.getQuantityAvailable(),
                "Initialisation du stock",
                "PROD-" + saved.getProductId()
        );

        checkAndPublishLowStock(saved);
        return mapper.toInventoryResponse(saved);
    }

    @Transactional
    public void initializeFromProductEvent(ProductCreatedPayload payload) {
        Inventory inventory = inventoryRepository.findByProductId(payload.getProductId()).orElse(null);
        if (inventory != null) {
            if (payload.getStoreId() != null) {
                inventory.setStoreId(payload.getStoreId());
            }
            if (payload.getPrice() != null) {
                inventory.setUnitPrice(payload.getPrice());
            }
            if (payload.getSku() != null) {
                inventory.setSku(payload.getSku());
            }
            inventoryRepository.save(inventory);
            return;
        }

        int initialQty = payload.getInitialQuantity() != null ? Math.max(0, payload.getInitialQuantity()) : 0;
        Inventory created = new Inventory(payload.getProductId(), payload.getStoreId(), initialQty, 5, payload.getPrice());
        created.setSku(payload.getSku());
        Inventory saved = inventoryRepository.save(created);
        recordAndSaveMovement(
                saved,
                MovementType.IN,
                initialQty,
                0,
                initialQty,
                "Creation automatique via evenement ProductCreated",
                "PROD-" + payload.getProductId()
        );
    }

    @Transactional(readOnly = true)
    public PagedResponse<InventoryResponse> getInventory(Long storeId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").ascending());
        Page<Inventory> result = (storeId != null)
                ? inventoryRepository.findByStoreId(storeId, pageable)
                : inventoryRepository.findAll(pageable);
        return PagedResponse.from(result.map(mapper::toInventoryResponse));
    }

    @Transactional(readOnly = true)
    public InventoryResponse getByProductId(Long productId) {
        Inventory inventory = findInventoryOrThrow(productId);
        return mapper.toInventoryResponse(inventory);
    }

    @Transactional(readOnly = true)
    public StockAvailabilityResponse checkAvailability(Long productId, int requestedQuantity) {
        if (requestedQuantity <= 0) {
            throw new IllegalArgumentException("La quantite demandee doit etre strictement positive");
        }
        Inventory inventory = findInventoryOrThrow(productId);
        return new StockAvailabilityResponse(
                inventory.getProductId(),
                requestedQuantity,
                inventory.getQuantityAvailable(),
                inventory.getMinimumQuantity(),
                inventory.checkAvailability(requestedQuantity),
                inventory.checkLowStock()
        );
    }

    @Transactional(readOnly = true)
    public List<InventoryResponse> getLowStockItems(Long storeId) {
        return inventoryRepository.findLowStockItems(storeId).stream()
                .map(mapper::toInventoryResponse)
                .toList();
    }

    @Transactional
    public InventoryResponse updateStock(Long productId, UpdateStockRequest request) {
        Inventory inventory = findInventoryOrThrow(productId);
        int previousQty = inventory.getQuantityAvailable();
        int newQty = request.getQuantity();

        inventory.updateStock(newQty);
        if (request.getMinimumQuantity() != null) {
            inventory.setMinimumQuantity(request.getMinimumQuantity());
        }
        if (request.getStoreId() != null) {
            inventory.setStoreId(request.getStoreId());
        }
        if (request.getUnitPrice() != null) {
            inventory.setUnitPrice(request.getUnitPrice());
        }

        Inventory saved = inventoryRepository.save(inventory);
        int delta = newQty - previousQty;
        if (delta != 0) {
            MovementType movementType = delta > 0 ? MovementType.IN : MovementType.ADJUSTMENT;
            String reason = request.getReason() != null && !request.getReason().isBlank()
                    ? request.getReason()
                    : "Mise a jour manuelle du stock";
            recordAndSaveMovement(saved, movementType, Math.abs(delta), previousQty, newQty, reason, "STOCK-" + productId);
        }

        checkAndPublishLowStock(saved);
        return mapper.toInventoryResponse(saved);
    }

    @Transactional
    public InventoryResponse adjustStock(Long productId, AdjustStockRequest request) {
        Inventory inventory = findInventoryOrThrow(productId);
        int previousQty = inventory.getQuantityAvailable();
        int delta = request.getDelta();

        if (delta == 0) {
            return mapper.toInventoryResponse(inventory);
        }

        int newQty = previousQty + delta;
        if (newQty < 0) {
            throw new InsufficientStockException(
                    "Stock insuffisant pour le produit " + productId + " (disponible: " + previousQty + ")"
            );
        }

        inventory.updateStock(newQty);
        Inventory saved = inventoryRepository.save(inventory);

        MovementType type = delta > 0 ? MovementType.IN : MovementType.OUT;
        String reason = request.getReason() != null && !request.getReason().isBlank()
                ? request.getReason()
                : (delta > 0 ? "Reapprovisionnement" : "Sortie de stock");
        recordAndSaveMovement(saved, type, Math.abs(delta), previousQty, newQty, reason, request.getReferenceId());

        checkAndPublishLowStock(saved);
        return mapper.toInventoryResponse(saved);
    }

    @Transactional
    public StockMovementResponse recordMovement(Long productId, RecordStockMovementRequest request) {
        Inventory inventory = findInventoryOrThrow(productId);
        int previousQty = inventory.getQuantityAvailable();
        int qty = request.getQuantity();
        MovementType type = request.getMovementType();

        switch (type) {
            case IN, RELEASE -> inventory.incrementStock(qty);
            case OUT, RESERVATION -> {
                if (!inventory.checkAvailability(qty)) {
                    throw new InsufficientStockException(
                            "Stock insuffisant pour le produit " + productId
                                    + " (demande: " + qty + ", disponible: " + previousQty + ")"
                    );
                }
                inventory.decrementStock(qty);
            }
            case ADJUSTMENT -> inventory.updateStock(qty);
        }

        Inventory saved = inventoryRepository.save(inventory);
        String reason = request.getReason() != null && !request.getReason().isBlank()
                ? request.getReason()
                : "Mouvement " + type.name();
        StockMovement movement = recordAndSaveMovement(
                saved,
                type,
                qty,
                previousQty,
                saved.getQuantityAvailable(),
                reason,
                request.getReferenceId()
        );

        checkAndPublishLowStock(saved);
        return mapper.toStockMovementResponse(movement);
    }

    @Transactional
    public Inventory reserveForOrder(Long productId, int quantity, String orderNumber) {
        Inventory inventory = findInventoryOrThrow(productId);
        if (!inventory.checkAvailability(quantity)) {
            throw new InsufficientStockException(
                    "Stock insuffisant pour le produit " + productId
                            + " (demande: " + quantity + ", disponible: " + inventory.getQuantityAvailable() + ")"
            );
        }

        int previousQty = inventory.getQuantityAvailable();
        inventory.decrementStock(quantity);
        Inventory saved = inventoryRepository.save(inventory);

        recordAndSaveMovement(
                saved,
                MovementType.OUT,
                quantity,
                previousQty,
                saved.getQuantityAvailable(),
                "Commande " + orderNumber,
                orderNumber
        );

        checkAndPublishLowStock(saved);
        return saved;
    }

    @Transactional
    public void releaseForCancelledOrder(Long productId, int quantity, String orderNumber) {
        releaseForOrderUpdate(productId, quantity, "Annulation commande " + orderNumber, orderNumber);
    }

    @Transactional
    public void releaseForOrderUpdate(Long productId, int quantity, String reason, String orderNumber) {
        Inventory inventory = findInventoryOrThrow(productId);
        int previousQty = inventory.getQuantityAvailable();
        inventory.incrementStock(quantity);
        Inventory saved = inventoryRepository.save(inventory);

        recordAndSaveMovement(
                saved,
                MovementType.RELEASE,
                quantity,
                previousQty,
                saved.getQuantityAvailable(),
                reason,
                orderNumber
        );
    }

    @Transactional(readOnly = true)
    public PagedResponse<StockMovementResponse> getMovementsByProduct(Long productId, int page, int size) {
        findInventoryOrThrow(productId);
        Pageable pageable = PageRequest.of(page, size);
        Page<StockMovement> movements = stockMovementRepository
                .findByInventoryProductIdOrderByMovementDateDesc(productId, pageable);
        return PagedResponse.from(movements.map(mapper::toStockMovementResponse));
    }

    @Transactional(readOnly = true)
    public PagedResponse<StockMovementResponse> getAllMovements(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<StockMovement> movements = stockMovementRepository.findAllByOrderByMovementDateDesc(pageable);
        return PagedResponse.from(movements.map(mapper::toStockMovementResponse));
    }

    public Inventory findInventoryOrThrow(Long productId) {
        return inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Stock introuvable pour le produit " + productId));
    }

    private StockMovement recordAndSaveMovement(Inventory inventory,
                                                MovementType type,
                                                int quantity,
                                                int previousQty,
                                                int newQty,
                                                String reason,
                                                String referenceId) {
        StockMovement movement = StockMovement.recordMovement(
                inventory, type, quantity, previousQty, newQty, reason, referenceId
        );
        return stockMovementRepository.save(movement);
    }

    private void checkAndPublishLowStock(Inventory inventory) {
        if (inventory.checkLowStock()) {
            eventPublisher.publishStockLow(inventory);
        }
    }
}
