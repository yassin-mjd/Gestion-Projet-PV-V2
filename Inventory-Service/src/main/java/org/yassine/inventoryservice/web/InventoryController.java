package org.yassine.inventoryservice.web;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.yassine.inventoryservice.services.InventoryService;
import org.yassine.inventoryservice.services.MaterialRequestService;
import org.yassine.inventoryservice.web.dto.CreateInventoryItemRequest;
import org.yassine.inventoryservice.web.dto.CreateMaterialRequest;
import org.yassine.inventoryservice.web.dto.CreateReservationRequest;
import org.yassine.inventoryservice.web.dto.InventoryItemResponse;
import org.yassine.inventoryservice.web.dto.InventoryMovementResponse;
import org.yassine.inventoryservice.web.dto.MaterialRequestDecision;
import org.yassine.inventoryservice.web.dto.MaterialRequestResponse;
import org.yassine.inventoryservice.web.dto.ReservationResponse;
import org.yassine.inventoryservice.web.dto.StockReceiptRequest;
import org.yassine.inventoryservice.web.dto.UpdateInventoryItemRequest;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;
    private final MaterialRequestService materialRequestService;

    public InventoryController(
            InventoryService inventoryService,
            MaterialRequestService materialRequestService
    ) {
        this.inventoryService = inventoryService;
        this.materialRequestService = materialRequestService;
    }

    @PostMapping("/items")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public InventoryItemResponse createItem(
            @Valid @RequestBody CreateInventoryItemRequest command
    ) {
        return inventoryService.createItem(command);
    }

    @GetMapping("/items")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER', 'TECHNICIAN')")
    public List<InventoryItemResponse> findItems(
            @RequestParam(defaultValue = "false") boolean includeInactive,
            @RequestParam(defaultValue = "false") boolean lowStockOnly,
            @AuthenticationPrincipal Jwt jwt
    ) {
        if (includeInactive && !JwtAccess.isAdmin(jwt)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Seul un administrateur peut voir les articles désactivés.");
        }
        return inventoryService.findItems(includeInactive, lowStockOnly);
    }

    @GetMapping("/items/{itemId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER', 'TECHNICIAN')")
    public InventoryItemResponse findItem(@PathVariable Long itemId) {
        return inventoryService.findItem(itemId);
    }

    @PutMapping("/items/{itemId}")
    @PreAuthorize("hasRole('ADMIN')")
    public InventoryItemResponse updateItem(
            @PathVariable Long itemId,
            @Valid @RequestBody UpdateInventoryItemRequest command
    ) {
        return inventoryService.updateItem(itemId, command);
    }

    @PostMapping("/items/{itemId}/receipts")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER')")
    public InventoryItemResponse receiveStock(
            @PathVariable Long itemId,
            @Valid @RequestBody StockReceiptRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return inventoryService.receiveStock(itemId, command, JwtAccess.userId(jwt));
    }

    @GetMapping("/items/{itemId}/movements")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER', 'TECHNICIAN')")
    public List<InventoryMovementResponse> findMovements(@PathVariable Long itemId) {
        return inventoryService.findMovements(itemId);
    }

    @PostMapping("/reservations")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER')")
    public ReservationResponse reserve(
            @Valid @RequestBody CreateReservationRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return inventoryService.reserve(
                command,
                JwtAccess.userId(jwt),
                JwtAccess.isAdmin(jwt),
                jwt.getTokenValue()
        );
    }

    @GetMapping("/interventions/{interventionId}/reservations")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER', 'TECHNICIAN')")
    public List<ReservationResponse> findReservations(
            @PathVariable Long interventionId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return inventoryService.findReservations(
                interventionId,
                JwtAccess.userId(jwt),
                JwtAccess.isAdmin(jwt),
                JwtAccess.isProjectManager(jwt)
        );
    }

    @PostMapping("/reservations/{reservationId}/consume")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER', 'TECHNICIAN')")
    public ReservationResponse consumeReservation(
            @PathVariable Long reservationId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return inventoryService.consumeReservation(
                reservationId,
                JwtAccess.userId(jwt),
                JwtAccess.isAdmin(jwt),
                JwtAccess.isProjectManager(jwt)
        );
    }

    @PostMapping("/reservations/{reservationId}/release")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER')")
    public ReservationResponse releaseReservation(
            @PathVariable Long reservationId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return inventoryService.releaseReservation(
                reservationId,
                JwtAccess.userId(jwt),
                JwtAccess.isAdmin(jwt),
                JwtAccess.isProjectManager(jwt)
        );
    }

    @PostMapping("/material-requests")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('TECHNICIAN')")
    public MaterialRequestResponse createMaterialRequest(
            @Valid @RequestBody CreateMaterialRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return materialRequestService.create(
                command,
                JwtAccess.userId(jwt),
                jwt.getTokenValue()
        );
    }

    @GetMapping("/material-requests")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER', 'TECHNICIAN')")
    public List<MaterialRequestResponse> findMaterialRequests(
            @RequestParam(required = false) Long interventionId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return materialRequestService.findAll(
                interventionId,
                JwtAccess.userId(jwt),
                JwtAccess.isAdmin(jwt),
                JwtAccess.isProjectManager(jwt)
        );
    }

    @PatchMapping("/material-requests/{requestId}/approve")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER')")
    public MaterialRequestResponse approveMaterialRequest(
            @PathVariable Long requestId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return materialRequestService.approve(
                requestId,
                JwtAccess.userId(jwt),
                JwtAccess.isAdmin(jwt),
                jwt.getTokenValue()
        );
    }

    @PatchMapping("/material-requests/{requestId}/reject")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER')")
    public MaterialRequestResponse rejectMaterialRequest(
            @PathVariable Long requestId,
            @Valid @RequestBody MaterialRequestDecision command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return materialRequestService.reject(
                requestId,
                JwtAccess.userId(jwt),
                JwtAccess.isAdmin(jwt),
                command
        );
    }
}
