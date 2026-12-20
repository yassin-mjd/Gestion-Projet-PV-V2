package org.yassine.inventoryservice.services;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;
import org.yassine.inventoryservice.entities.InventoryItem;
import org.yassine.inventoryservice.entities.InventoryMovement;
import org.yassine.inventoryservice.entities.PurchaseOrder;
import org.yassine.inventoryservice.entities.PurchaseOrderLine;
import org.yassine.inventoryservice.enums.MovementType;
import org.yassine.inventoryservice.enums.PurchaseOrderStatus;
import org.yassine.inventoryservice.repositories.InventoryItemRepository;
import org.yassine.inventoryservice.repositories.InventoryMovementRepository;
import org.yassine.inventoryservice.repositories.PurchaseOrderRepository;
import org.yassine.inventoryservice.web.dto.ChangePurchaseOrderStatusRequest;
import org.yassine.inventoryservice.web.dto.CreatePurchaseOrderRequest;
import org.yassine.inventoryservice.web.dto.PurchaseOrderLineRequest;
import org.yassine.inventoryservice.web.dto.PurchaseOrderResponse;
import org.yassine.inventoryservice.web.dto.ReceivePurchaseOrderLineRequest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Validated
@Transactional
public class PurchaseOrderService {

    private final PurchaseOrderRepository orderRepository;
    private final InventoryItemRepository itemRepository;
    private final InventoryMovementRepository movementRepository;
    private final SupplierService supplierService;

    public PurchaseOrderService(
            PurchaseOrderRepository orderRepository,
            InventoryItemRepository itemRepository,
            InventoryMovementRepository movementRepository,
            SupplierService supplierService
    ) {
        this.orderRepository = orderRepository;
        this.itemRepository = itemRepository;
        this.movementRepository = movementRepository;
        this.supplierService = supplierService;
    }

    public PurchaseOrderResponse create(
            @NotNull @Valid CreatePurchaseOrderRequest command,
            @NotNull @Positive Long actorId
    ) {
        var supplier = supplierService.getSupplier(command.supplierId());
        if (!supplier.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Un bon de commande ne peut pas être créé pour un fournisseur désactivé."
            );
        }

        PurchaseOrder order = new PurchaseOrder();
        order.setOrderNumber("PO-" + UUID.randomUUID().toString()
                .replace("-", "").substring(0, 18).toUpperCase(java.util.Locale.ROOT));
        order.setSupplier(supplier);
        order.setCreatedById(actorId);
        order.setNotes(clean(command.notes()));
        for (PurchaseOrderLineRequest requestedLine : command.lines()) {
            InventoryItem item = itemRepository.findById(requestedLine.itemId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Article d'inventaire introuvable: " + requestedLine.itemId()
                    ));
            if (!item.isActive()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "L'article " + item.getSku() + " est désactivé."
                );
            }
            PurchaseOrderLine line = new PurchaseOrderLine();
            line.setItem(item);
            line.setOrderedQuantity(requestedLine.quantity());
            line.setUnitCost(requestedLine.unitCost());
            line.setReceivedQuantity(BigDecimal.ZERO);
            order.addLine(line);
        }
        return PurchaseOrderResponse.from(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public List<PurchaseOrderResponse> findAll() {
        return orderRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(PurchaseOrderResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public PurchaseOrderResponse findById(@NotNull @Positive Long orderId) {
        return PurchaseOrderResponse.from(getOrder(orderId));
    }

    public PurchaseOrderResponse changeStatus(
            @NotNull @Positive Long orderId,
            @NotNull @Valid ChangePurchaseOrderStatusRequest command
    ) {
        PurchaseOrder order = getOrderForUpdate(orderId);
        PurchaseOrderStatus next = command.status();
        boolean allowed = switch (order.getStatus()) {
            case DRAFT -> next == PurchaseOrderStatus.ORDERED || next == PurchaseOrderStatus.CANCELLED;
            case ORDERED, PARTIALLY_RECEIVED -> next == PurchaseOrderStatus.CANCELLED;
            case RECEIVED, CANCELLED -> false;
        };
        if (!allowed) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cette transition de statut du bon de commande n'est pas autorisée."
            );
        }
        order.setStatus(next);
        if (next == PurchaseOrderStatus.ORDERED) {
            order.setOrderedAt(LocalDateTime.now());
        }
        return PurchaseOrderResponse.from(orderRepository.save(order));
    }

    public PurchaseOrderResponse receiveLine(
            @NotNull @Positive Long orderId,
            @NotNull @Valid ReceivePurchaseOrderLineRequest command,
            @NotNull @Positive Long actorId
    ) {
        PurchaseOrder order = getOrderForUpdate(orderId);
        if (order.getStatus() != PurchaseOrderStatus.ORDERED
                && order.getStatus() != PurchaseOrderStatus.PARTIALLY_RECEIVED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Seule une commande envoyée au fournisseur peut recevoir du stock."
            );
        }
        PurchaseOrderLine line = order.getLines().stream()
                .filter(candidate -> candidate.getId().equals(command.lineId()))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Ligne introuvable dans ce bon de commande."
                ));
        BigDecimal remaining = line.getOrderedQuantity().subtract(line.getReceivedQuantity());
        if (command.quantity().compareTo(remaining) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La quantité reçue dépasse la quantité restante de la ligne."
            );
        }

        InventoryItem item = itemRepository.findByIdForUpdate(line.getItem().getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Article d'inventaire introuvable."
                ));
        if (!item.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Un article désactivé ne peut pas recevoir de stock."
            );
        }
        item.setQuantityOnHand(item.getQuantityOnHand().add(command.quantity()));
        itemRepository.save(item);
        line.setReceivedQuantity(line.getReceivedQuantity().add(command.quantity()));
        recordReceiptMovement(order, item, command, actorId);

        boolean complete = order.getLines().stream().allMatch(orderLine ->
                orderLine.getReceivedQuantity().compareTo(orderLine.getOrderedQuantity()) >= 0
        );
        order.setStatus(complete
                ? PurchaseOrderStatus.RECEIVED
                : PurchaseOrderStatus.PARTIALLY_RECEIVED);
        return PurchaseOrderResponse.from(orderRepository.save(order));
    }

    private void recordReceiptMovement(
            PurchaseOrder order,
            InventoryItem item,
            ReceivePurchaseOrderLineRequest command,
            Long actorId
    ) {
        InventoryMovement movement = new InventoryMovement();
        movement.setItem(item);
        movement.setType(MovementType.RECEIPT);
        movement.setQuantity(command.quantity());
        movement.setReferenceType("PURCHASE_ORDER");
        movement.setReferenceId(order.getId());
        movement.setPerformedById(actorId);
        movement.setNote(clean(command.note()));
        movementRepository.save(movement);
    }

    private PurchaseOrder getOrder(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Bon de commande introuvable."
                ));
    }

    private PurchaseOrder getOrderForUpdate(Long id) {
        return orderRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Bon de commande introuvable."
                ));
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
