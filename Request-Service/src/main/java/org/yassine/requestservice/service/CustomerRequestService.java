package org.yassine.requestservice.service;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;
import org.yassine.requestservice.entities.CustomerRequest;
import org.yassine.requestservice.enums.RequestStatus;
import org.yassine.requestservice.enums.RequestType;
import org.yassine.requestservice.repositories.CustomerRequestRepository;
import org.yassine.requestservice.web.dto.CreateCustomerRequest;
import org.yassine.requestservice.web.dto.CustomerRequestResponse;

import java.util.List;

@Service
@Validated
@Transactional
public class CustomerRequestService {

    private final CustomerRequestRepository repository;

    public CustomerRequestService(CustomerRequestRepository repository) {
        this.repository = repository;
    }

    public CustomerRequestResponse create(
            @NotNull Long clientId,
            @NotNull @Valid CreateCustomerRequest command
    ) {
        if (command.requestType() == RequestType.INSTALLATION
                && command.installationType() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le type d'installation est obligatoire."
            );
        }

        CustomerRequest request = new CustomerRequest();
        request.setClientId(clientId);
        request.setRequestType(command.requestType());
        request.setInstallationType(command.installationType());
        request.setCity(command.city().trim());
        request.setSiteAddress(command.siteAddress());
        request.setDescription(command.description().trim());
        request.setStatus(RequestStatus.SUBMITTED);

        return CustomerRequestResponse.from(repository.save(request));
    }

    @Transactional(readOnly = true)
    public List<CustomerRequestResponse> findAll(RequestStatus status) {
        List<CustomerRequest> requests = status == null
                ? repository.findAllByOrderByCreatedAtDesc()
                : repository.findAllByStatusOrderByCreatedAtDesc(status);

        return requests.stream()
                .map(CustomerRequestResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CustomerRequestResponse> findByClientId(
            @NotNull @Positive Long clientId,
            RequestStatus status
    ) {
        List<CustomerRequest> requests = status == null
                ? repository.findAllByClientIdOrderByCreatedAtDesc(clientId)
                : repository.findAllByClientIdAndStatusOrderByCreatedAtDesc(
                        clientId,
                        status
                );

        return requests.stream()
                .map(CustomerRequestResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public CustomerRequestResponse findById(Long id) {
        CustomerRequest request = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Demande introuvable."
                ));

        return CustomerRequestResponse.from(request);
    }
}
