package org.yassine.inventoryservice.services;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;
import org.yassine.inventoryservice.entities.Supplier;
import org.yassine.inventoryservice.repositories.SupplierRepository;
import org.yassine.inventoryservice.web.dto.CreateSupplierRequest;
import org.yassine.inventoryservice.web.dto.SupplierResponse;
import org.yassine.inventoryservice.web.dto.UpdateSupplierRequest;

import java.util.List;

@Service
@Validated
@Transactional
public class SupplierService {

    private final SupplierRepository repository;

    public SupplierService(SupplierRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<SupplierResponse> findAll(boolean includeInactive) {
        List<Supplier> suppliers = includeInactive
                ? repository.findAllByOrderByNameAsc()
                : repository.findAllByActiveTrueOrderByNameAsc();
        return suppliers.stream().map(SupplierResponse::from).toList();
    }

    public SupplierResponse create(@NotNull @Valid CreateSupplierRequest command) {
        Supplier supplier = new Supplier();
        apply(supplier, command.name(), command.contactName(), command.email(),
                command.phoneNumber(), command.address());
        supplier.setActive(true);
        return SupplierResponse.from(repository.save(supplier));
    }

    public SupplierResponse update(
            @NotNull @Positive Long supplierId,
            @NotNull @Valid UpdateSupplierRequest command
    ) {
        Supplier supplier = getSupplier(supplierId);
        apply(supplier, command.name(), command.contactName(), command.email(),
                command.phoneNumber(), command.address());
        supplier.setActive(command.active());
        return SupplierResponse.from(repository.save(supplier));
    }

    @Transactional(readOnly = true)
    public Supplier getSupplier(@NotNull @Positive Long supplierId) {
        return repository.findById(supplierId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Fournisseur introuvable."
                ));
    }

    private void apply(
            Supplier supplier,
            String name,
            String contactName,
            String email,
            String phoneNumber,
            String address
    ) {
        supplier.setName(name.trim());
        supplier.setContactName(clean(contactName));
        supplier.setEmail(clean(email));
        supplier.setPhoneNumber(clean(phoneNumber));
        supplier.setAddress(clean(address));
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
