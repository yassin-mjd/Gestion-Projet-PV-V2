package org.yassine.inventoryservice.web;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.yassine.inventoryservice.services.PurchaseOrderService;
import org.yassine.inventoryservice.web.dto.ChangePurchaseOrderStatusRequest;
import org.yassine.inventoryservice.web.dto.CreatePurchaseOrderRequest;
import org.yassine.inventoryservice.web.dto.PurchaseOrderResponse;
import org.yassine.inventoryservice.web.dto.ReceivePurchaseOrderLineRequest;

import java.util.List;

@RestController
@RequestMapping("/api/inventory/purchase-orders")
public class PurchaseOrderController {

    private final PurchaseOrderService purchaseOrderService;

    public PurchaseOrderController(PurchaseOrderService purchaseOrderService) {
        this.purchaseOrderService = purchaseOrderService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER')")
    public List<PurchaseOrderResponse> findAll() {
        return purchaseOrderService.findAll();
    }

    @GetMapping("/{orderId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER')")
    public PurchaseOrderResponse findById(@PathVariable Long orderId) {
        return purchaseOrderService.findById(orderId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER')")
    public PurchaseOrderResponse create(
            @Valid @RequestBody CreatePurchaseOrderRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return purchaseOrderService.create(command, JwtAccess.userId(jwt));
    }

    @PatchMapping("/{orderId}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER')")
    public PurchaseOrderResponse changeStatus(
            @PathVariable Long orderId,
            @Valid @RequestBody ChangePurchaseOrderStatusRequest command
    ) {
        return purchaseOrderService.changeStatus(orderId, command);
    }

    @PostMapping("/{orderId}/receipts")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER')")
    public PurchaseOrderResponse receiveLine(
            @PathVariable Long orderId,
            @Valid @RequestBody ReceivePurchaseOrderLineRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return purchaseOrderService.receiveLine(
                orderId,
                command,
                JwtAccess.userId(jwt)
        );
    }
}
