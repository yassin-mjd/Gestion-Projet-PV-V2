package org.yassine.inventoryservice.web;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.yassine.inventoryservice.services.SupplierService;
import org.yassine.inventoryservice.web.dto.CreateSupplierRequest;
import org.yassine.inventoryservice.web.dto.SupplierResponse;
import org.yassine.inventoryservice.web.dto.UpdateSupplierRequest;

import java.util.List;

@RestController
@RequestMapping("/api/inventory/suppliers")
public class SupplierController {

    private final SupplierService supplierService;

    public SupplierController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('PERM_INVENTORY_MANAGE')")
    public List<SupplierResponse> findAll(
            @RequestParam(defaultValue = "false") boolean includeInactive,
            @AuthenticationPrincipal Jwt jwt
    ) {
        if (includeInactive && !JwtAccess.isAdmin(jwt)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Seul un administrateur peut voir les fournisseurs désactivés."
            );
        }
        return supplierService.findAll(includeInactive);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PERM_INVENTORY_CATALOG_MANAGE')")
    public SupplierResponse create(@Valid @RequestBody CreateSupplierRequest command) {
        return supplierService.create(command);
    }

    @PutMapping("/{supplierId}")
    @PreAuthorize("hasAuthority('PERM_INVENTORY_CATALOG_MANAGE')")
    public SupplierResponse update(
            @PathVariable Long supplierId,
            @Valid @RequestBody UpdateSupplierRequest command
    ) {
        return supplierService.update(supplierId, command);
    }
}
