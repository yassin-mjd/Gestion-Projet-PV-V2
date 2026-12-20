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
import org.yassine.inventoryservice.entities.MaterialRequest;
import org.yassine.inventoryservice.entities.MaterialRequestLine;
import org.yassine.inventoryservice.enums.MaterialRequestStatus;
import org.yassine.inventoryservice.integration.InterventionClient;
import org.yassine.inventoryservice.integration.InterventionDetails;
import org.yassine.inventoryservice.repositories.InventoryItemRepository;
import org.yassine.inventoryservice.repositories.MaterialRequestRepository;
import org.yassine.inventoryservice.web.dto.CreateMaterialRequest;
import org.yassine.inventoryservice.web.dto.CreateReservationRequest;
import org.yassine.inventoryservice.web.dto.MaterialRequestDecision;
import org.yassine.inventoryservice.web.dto.MaterialRequestResponse;
import org.yassine.inventoryservice.web.dto.ReservationLineRequest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
@Validated
@Transactional
public class MaterialRequestService {

    private final MaterialRequestRepository requestRepository;
    private final InventoryItemRepository itemRepository;
    private final InterventionClient interventionClient;
    private final InventoryService inventoryService;

    public MaterialRequestService(
            MaterialRequestRepository requestRepository,
            InventoryItemRepository itemRepository,
            InterventionClient interventionClient,
            InventoryService inventoryService
    ) {
        this.requestRepository = requestRepository;
        this.itemRepository = itemRepository;
        this.interventionClient = interventionClient;
        this.inventoryService = inventoryService;
    }

    public MaterialRequestResponse create(
            @NotNull @Valid CreateMaterialRequest command,
            @NotNull @Positive Long technicianId,
            @NotNull String accessToken
    ) {
        InterventionDetails intervention = interventionClient.verifyMaterialRequestTarget(
                command.interventionId(),
                technicianId,
                accessToken
        );
        Map<Long, BigDecimal> quantities = new TreeMap<>();
        command.lines().forEach(line -> quantities.merge(
                line.itemId(),
                line.quantity(),
                BigDecimal::add
        ));

        MaterialRequest request = new MaterialRequest();
        request.setInterventionId(command.interventionId());
        request.setTechnicianId(technicianId);
        request.setProjectManagerId(intervention.projectManagerId());
        request.setRequestedById(technicianId);
        request.setRequestNote(clean(command.note()));
        for (Map.Entry<Long, BigDecimal> requestedLine : quantities.entrySet()) {
            InventoryItem item = itemRepository.findById(requestedLine.getKey())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Article d'inventaire introuvable: " + requestedLine.getKey()
                    ));
            if (!item.isActive()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "L'article " + item.getSku() + " est désactivé."
                );
            }
            MaterialRequestLine line = new MaterialRequestLine();
            line.setItem(item);
            line.setQuantity(requestedLine.getValue());
            request.addLine(line);
        }
        return MaterialRequestResponse.from(requestRepository.save(request));
    }

    @Transactional(readOnly = true)
    public List<MaterialRequestResponse> findAll(
            Long interventionId,
            @NotNull @Positive Long actorId,
            boolean admin,
            boolean projectManager
    ) {
        List<MaterialRequest> requests = admin
                ? requestRepository.findAllByOrderByCreatedAtDesc()
                : projectManager
                        ? requestRepository.findAllByProjectManagerIdOrderByCreatedAtDesc(actorId)
                        : requestRepository.findAllByTechnicianIdOrderByCreatedAtDesc(actorId);

        return requests.stream()
                .filter(request -> interventionId == null
                        || interventionId.equals(request.getInterventionId()))
                .map(MaterialRequestResponse::from)
                .toList();
    }

    public MaterialRequestResponse approve(
            @NotNull @Positive Long requestId,
            @NotNull @Positive Long reviewerId,
            boolean admin,
            @NotNull String accessToken
    ) {
        MaterialRequest request = getForUpdate(requestId);
        requireReviewerAccess(request, reviewerId, admin);
        if (request.getStatus() != MaterialRequestStatus.SUBMITTED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Seule une demande de matériel en attente peut être approuvée."
            );
        }

        List<ReservationLineRequest> lines = request.getLines().stream()
                .map(line -> new ReservationLineRequest(
                        line.getItem().getId(),
                        line.getQuantity()
                ))
                .toList();
        var reservation = inventoryService.reserve(
                new CreateReservationRequest(
                        request.getInterventionId(),
                        request.getTechnicianId(),
                        lines
                ),
                reviewerId,
                admin,
                accessToken
        );

        request.setStatus(MaterialRequestStatus.APPROVED);
        request.setReviewedById(reviewerId);
        request.setReviewedAt(LocalDateTime.now());
        request.setDecisionNote("Approved and reserved the requested stock.");
        request.setReservationId(reservation.id());
        return MaterialRequestResponse.from(requestRepository.save(request));
    }

    public MaterialRequestResponse reject(
            @NotNull @Positive Long requestId,
            @NotNull @Positive Long reviewerId,
            boolean admin,
            @NotNull @Valid MaterialRequestDecision command
    ) {
        MaterialRequest request = getForUpdate(requestId);
        requireReviewerAccess(request, reviewerId, admin);
        if (request.getStatus() != MaterialRequestStatus.SUBMITTED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Seule une demande de matériel en attente peut être refusée."
            );
        }
        request.setStatus(MaterialRequestStatus.REJECTED);
        request.setReviewedById(reviewerId);
        request.setReviewedAt(LocalDateTime.now());
        request.setDecisionNote(command.note().trim());
        return MaterialRequestResponse.from(requestRepository.save(request));
    }

    private MaterialRequest getForUpdate(Long requestId) {
        return requestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Demande de matériel introuvable."
                ));
    }

    private void requireReviewerAccess(MaterialRequest request, Long reviewerId, boolean admin) {
        if (!admin && !reviewerId.equals(request.getProjectManagerId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Seul le chef de projet responsable peut traiter cette demande."
            );
        }
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
