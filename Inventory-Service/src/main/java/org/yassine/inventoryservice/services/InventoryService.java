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
import org.yassine.inventoryservice.entities.InventoryReservation;
import org.yassine.inventoryservice.entities.InventoryReservationLine;
import org.yassine.inventoryservice.enums.MovementType;
import org.yassine.inventoryservice.enums.ReservationStatus;
import org.yassine.inventoryservice.integration.InterventionClient;
import org.yassine.inventoryservice.integration.InterventionDetails;
import org.yassine.inventoryservice.repositories.InventoryItemRepository;
import org.yassine.inventoryservice.repositories.InventoryMovementRepository;
import org.yassine.inventoryservice.repositories.InventoryReservationRepository;
import org.yassine.inventoryservice.web.dto.CreateInventoryItemRequest;
import org.yassine.inventoryservice.web.dto.CreateReservationRequest;
import org.yassine.inventoryservice.web.dto.InventoryItemResponse;
import org.yassine.inventoryservice.web.dto.InventoryMovementResponse;
import org.yassine.inventoryservice.web.dto.ReservationResponse;
import org.yassine.inventoryservice.web.dto.StockReceiptRequest;
import org.yassine.inventoryservice.web.dto.UpdateInventoryItemRequest;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

@Service
@Validated
public class InventoryService {

    private final InventoryItemRepository itemRepository;
    private final InventoryMovementRepository movementRepository;
    private final InventoryReservationRepository reservationRepository;
    private final InterventionClient interventionClient;

    public InventoryService(
            InventoryItemRepository itemRepository,
            InventoryMovementRepository movementRepository,
            InventoryReservationRepository reservationRepository,
            InterventionClient interventionClient
    ) {
        this.itemRepository = itemRepository;
        this.movementRepository = movementRepository;
        this.reservationRepository = reservationRepository;
        this.interventionClient = interventionClient;
    }

    @Transactional
    public InventoryItemResponse createItem(@NotNull @Valid CreateInventoryItemRequest command) {
        String sku = command.sku().trim().toUpperCase(Locale.ROOT);
        if (itemRepository.existsBySkuIgnoreCase(sku)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce SKU existe déjà.");
        }

        InventoryItem item = new InventoryItem();
        item.setSku(sku);
        item.setName(command.name().trim());
        item.setDescription(clean(command.description()));
        item.setCategory(command.category());
        item.setUnit(command.unit());
        item.setMinimumStock(command.minimumStock());
        return InventoryItemResponse.from(itemRepository.save(item));
    }

    @Transactional(readOnly = true)
    public List<InventoryItemResponse> findItems(boolean includeInactive, boolean lowStockOnly) {
        List<InventoryItem> items = includeInactive
                ? itemRepository.findAllByOrderByNameAsc()
                : itemRepository.findAllByActiveTrueOrderByNameAsc();
        return items.stream()
                .map(InventoryItemResponse::from)
                .filter(item -> !lowStockOnly || item.lowStock())
                .toList();
    }

    @Transactional(readOnly = true)
    public InventoryItemResponse findItem(@NotNull @Positive Long itemId) {
        return InventoryItemResponse.from(getItem(itemId));
    }

    @Transactional
    public InventoryItemResponse updateItem(
            @NotNull @Positive Long itemId,
            @NotNull @Valid UpdateInventoryItemRequest command
    ) {
        InventoryItem item = getItemForUpdate(itemId);
        if (item.getUnit() != command.unit()
                && (item.getQuantityOnHand().signum() > 0
                || item.getQuantityReserved().signum() > 0
                || movementRepository.existsByItem_Id(itemId))) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "L'unité d'un article ayant un stock ou un historique ne peut pas être modifiée."
            );
        }
        String sku = command.sku().trim().toUpperCase(Locale.ROOT);
        if (itemRepository.existsBySkuIgnoreCaseAndIdNot(sku, itemId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce SKU existe déjà.");
        }
        if (!command.active() && item.getQuantityReserved().signum() > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Un article réservé ne peut pas être désactivé."
            );
        }

        item.setSku(sku);
        item.setName(command.name().trim());
        item.setDescription(clean(command.description()));
        item.setCategory(command.category());
        item.setUnit(command.unit());
        item.setMinimumStock(command.minimumStock());
        item.setActive(command.active());
        return InventoryItemResponse.from(itemRepository.save(item));
    }

    @Transactional
    public InventoryItemResponse receiveStock(
            @NotNull @Positive Long itemId,
            @NotNull @Valid StockReceiptRequest command,
            @NotNull @Positive Long actorId
    ) {
        InventoryItem item = getItemForUpdate(itemId);
        requireActive(item);
        item.setQuantityOnHand(item.getQuantityOnHand().add(command.quantity()));
        itemRepository.save(item);
        recordMovement(
                item,
                MovementType.RECEIPT,
                command.quantity(),
                "STOCK_RECEIPT",
                null,
                actorId,
                clean(command.note())
        );
        return InventoryItemResponse.from(item);
    }

    @Transactional(readOnly = true)
    public List<InventoryMovementResponse> findMovements(@NotNull @Positive Long itemId) {
        getItem(itemId);
        return movementRepository.findAllByItem_IdOrderByCreatedAtDesc(itemId).stream()
                .map(InventoryMovementResponse::from)
                .toList();
    }

    @Transactional
    public ReservationResponse reserve(
            @NotNull @Valid CreateReservationRequest command,
            @NotNull @Positive Long actorId,
            boolean admin,
            @NotNull String accessToken
    ) {
        InterventionDetails intervention = interventionClient.verifyReservationTarget(
                command.interventionId(),
                command.technicianId(),
                actorId,
                admin,
                accessToken
        );
        Map<Long, BigDecimal> quantities = new TreeMap<>();
        command.lines().forEach(line -> quantities.merge(
                line.itemId(),
                line.quantity(),
                BigDecimal::add
        ));

        Map<Long, InventoryItem> lockedItems = new TreeMap<>();
        for (Map.Entry<Long, BigDecimal> requestLine : quantities.entrySet()) {
            InventoryItem item = getItemForUpdate(requestLine.getKey());
            requireActive(item);
            BigDecimal available = item.getQuantityOnHand().subtract(item.getQuantityReserved());
            if (available.compareTo(requestLine.getValue()) < 0) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Stock insuffisant pour l'article " + item.getSku() + "."
                );
            }
            lockedItems.put(item.getId(), item);
        }

        InventoryReservation reservation = new InventoryReservation();
        reservation.setInterventionId(command.interventionId());
        reservation.setCreatedById(actorId);
        reservation.setProjectManagerId(intervention.projectManagerId());
        reservation.setTechnicianId(intervention.assignedTechnicianId());
        reservation = reservationRepository.save(reservation);

        for (Map.Entry<Long, BigDecimal> requestLine : quantities.entrySet()) {
            InventoryItem item = lockedItems.get(requestLine.getKey());
            BigDecimal quantity = requestLine.getValue();
            item.setQuantityReserved(item.getQuantityReserved().add(quantity));
            InventoryReservationLine line = new InventoryReservationLine();
            line.setItem(item);
            line.setQuantity(quantity);
            reservation.addLine(line);
            recordMovement(
                    item,
                    MovementType.RESERVED,
                    quantity,
                    "RESERVATION",
                    reservation.getId(),
                    actorId,
                    null
            );
        }
        return ReservationResponse.from(reservationRepository.save(reservation));
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> findReservations(
            @NotNull @Positive Long interventionId,
            @NotNull @Positive Long actorId,
            boolean admin,
            boolean projectManager
    ) {
        return reservationRepository
                .findAllByInterventionIdOrderByCreatedAtDesc(interventionId)
                .stream()
                .filter(reservation -> admin
                        || (projectManager && reservation.getProjectManagerId().equals(actorId))
                        || actorId.equals(reservation.getTechnicianId()))
                .map(ReservationResponse::from)
                .toList();
    }

    @Transactional
    public ReservationResponse consumeReservation(
            @NotNull @Positive Long reservationId,
            @NotNull @Positive Long actorId,
            boolean admin,
            boolean projectManager
    ) {
        InventoryReservation reservation = getReservationForUpdate(reservationId);
        if (!admin
                && !(projectManager && actorId.equals(reservation.getProjectManagerId()))
                && !actorId.equals(reservation.getTechnicianId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette réservation ne vous est pas assignée.");
        }
        if (reservation.getStatus() == ReservationStatus.CONSUMED) {
            return ReservationResponse.from(reservation);
        }
        if (reservation.getStatus() != ReservationStatus.RESERVED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette réservation est déjà libérée.");
        }

        for (InventoryReservationLine line : orderedLines(reservation)) {
            InventoryItem item = getItemForUpdate(line.getItem().getId());
            BigDecimal quantity = line.getQuantity();
            if (item.getQuantityReserved().compareTo(quantity) < 0
                    || item.getQuantityOnHand().compareTo(quantity) < 0) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Le stock de l'article " + item.getSku() + " est incohérent."
                );
            }
            item.setQuantityReserved(item.getQuantityReserved().subtract(quantity));
            item.setQuantityOnHand(item.getQuantityOnHand().subtract(quantity));
            recordMovement(
                    item,
                    MovementType.CONSUMED,
                    quantity,
                    "RESERVATION",
                    reservation.getId(),
                    actorId,
                    null
            );
        }
        reservation.setStatus(ReservationStatus.CONSUMED);
        return ReservationResponse.from(reservationRepository.save(reservation));
    }

    @Transactional
    public ReservationResponse releaseReservation(
            @NotNull @Positive Long reservationId,
            @NotNull @Positive Long actorId,
            boolean admin,
            boolean projectManager
    ) {
        InventoryReservation reservation = getReservationForUpdate(reservationId);
        if (!admin && (!projectManager || !actorId.equals(reservation.getProjectManagerId()))) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Seul le chef de projet responsable ou un administrateur peut libérer cette réservation."
            );
        }
        if (reservation.getStatus() == ReservationStatus.RELEASED) {
            return ReservationResponse.from(reservation);
        }
        if (reservation.getStatus() != ReservationStatus.RESERVED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Un stock déjà consommé ne peut pas être libéré.");
        }

        for (InventoryReservationLine line : orderedLines(reservation)) {
            InventoryItem item = getItemForUpdate(line.getItem().getId());
            BigDecimal quantity = line.getQuantity();
            if (item.getQuantityReserved().compareTo(quantity) < 0) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Le stock réservé de l'article " + item.getSku() + " est incohérent."
                );
            }
            item.setQuantityReserved(item.getQuantityReserved().subtract(quantity));
            recordMovement(
                    item,
                    MovementType.RELEASED,
                    quantity,
                    "RESERVATION",
                    reservation.getId(),
                    actorId,
                    null
            );
        }
        reservation.setStatus(ReservationStatus.RELEASED);
        return ReservationResponse.from(reservationRepository.save(reservation));
    }

    private InventoryItem getItem(Long id) {
        return itemRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Article introuvable."));
    }

    private InventoryItem getItemForUpdate(Long id) {
        return itemRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Article introuvable."));
    }

    private InventoryReservation getReservationForUpdate(Long id) {
        return reservationRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Réservation introuvable."));
    }

    private void requireActive(InventoryItem item) {
        if (!item.isActive()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cet article est désactivé.");
        }
    }

    private List<InventoryReservationLine> orderedLines(InventoryReservation reservation) {
        return reservation.getLines().stream()
                .sorted((left, right) -> left.getItem().getId().compareTo(right.getItem().getId()))
                .toList();
    }

    private void recordMovement(
            InventoryItem item,
            MovementType type,
            BigDecimal quantity,
            String referenceType,
            Long referenceId,
            Long actorId,
            String note
    ) {
        InventoryMovement movement = new InventoryMovement();
        movement.setItem(item);
        movement.setType(type);
        movement.setQuantity(quantity);
        movement.setReferenceType(referenceType);
        movement.setReferenceId(referenceId);
        movement.setPerformedById(actorId);
        movement.setNote(note);
        movementRepository.save(movement);
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
