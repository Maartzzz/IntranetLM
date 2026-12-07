package com.lmoving.intranet.osinterna.schedule;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import com.lmoving.intranet.audit.AuditLogService;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.lmoving.intranet.osinterna.InternalServiceOrder;
import com.lmoving.intranet.osinterna.InternalServiceOrderFcl;
import com.lmoving.intranet.osinterna.InternalServiceOrderFclRepository;
import com.lmoving.intranet.osinterna.InternalServiceOrderLcl;
import com.lmoving.intranet.osinterna.InternalServiceOrderLclRepository;
import com.lmoving.intranet.osinterna.InternalServiceOrderRepository;
import com.lmoving.intranet.status.StatusRepository;
import com.lmoving.intranet.vehicle.VehicleRepository;
import com.lmoving.intranet.driver.DriverRepository;
import com.lmoving.intranet.osinterna.schedule.dto.ScheduleFclDetailResponse;
import com.lmoving.intranet.osinterna.schedule.dto.ScheduleLclDetailResponse;
import com.lmoving.intranet.osinterna.schedule.dto.ScheduleOrderResponse;

@Service
@Transactional
public class InternalServiceOrderScheduleService {
    @Autowired private AuditLogService auditLogService;
    private final InternalServiceOrderRepository orderRepository;
    private final InternalServiceOrderFclRepository fclRepository;
    private final InternalServiceOrderLclRepository lclRepository;
    private final InternalServiceOrderScheduleExclusionRepository exclusionRepository;
    private final InternalServiceOrderScheduleHistoryService historyService;
    private final StatusRepository statusRepository;
    @Autowired private VehicleRepository vehicleRepository;
    @Autowired private DriverRepository driverRepository;

    public InternalServiceOrderScheduleService(
            InternalServiceOrderRepository orderRepository,
            InternalServiceOrderFclRepository fclRepository,
            InternalServiceOrderLclRepository lclRepository,
            InternalServiceOrderScheduleExclusionRepository exclusionRepository,
            InternalServiceOrderScheduleHistoryService historyService,
            StatusRepository statusRepository) {
        this.orderRepository = orderRepository;
        this.fclRepository = fclRepository;
        this.lclRepository = lclRepository;
        this.exclusionRepository = exclusionRepository;
        this.historyService = historyService;
        this.statusRepository = statusRepository;
    }

    @Transactional(readOnly = true)
    public long contarOrdenesCompletadas() {
        return orderRepository.countActiveCompletedOrders();
    }

    @Transactional(readOnly = true)
    public ScheduleGlobalSummaryResponse obtenerResumenGlobal() {
        return new ScheduleGlobalSummaryResponse(
                orderRepository.countByActiveTrueAndStatus_NameIgnoreCase("Pendiente de programación"),
                orderRepository.countByActiveTrueAndStatus_NameIgnoreCase("Programada"),
                orderRepository.countByActiveTrueAndStatus_NameIgnoreCase("En ejecución"),
                orderRepository.countOverdueOrders(LocalDate.now(ZoneId.of("America/Lima"))),
                orderRepository.countByActiveTrueAndStatus_NameIgnoreCase("Completada"));
    }

    @Transactional(readOnly = true)
    public ScheduleBoardResponse obtenerTablero(LocalDate startDate, LocalDate endDate) {
        validarPeriodo(startDate, endDate);

        List<InternalServiceOrder> scheduled = orderRepository.findScheduledForPeriod(startDate, endDate);
        List<InternalServiceOrder> available = new ArrayList<>(orderRepository.findAvailableForPeriod(startDate, endDate));

        List<InternalServiceOrderScheduleExclusion> exclusions =
                exclusionRepository.findAllByExcludedDateBetween(startDate, endDate);
        Set<String> excludedKeys = new HashSet<>();
        for (InternalServiceOrderScheduleExclusion exclusion : exclusions) {
            excludedKeys.add(key(exclusion.getInternalServiceOrder().getId(), exclusion.getExcludedDate()));
        }

        List<InternalServiceOrder> visibleScheduled = new ArrayList<>();
        for (InternalServiceOrder order : scheduled) {
            boolean finalStatus = order.getStatus() != null && order.getStatus().isFinalStatus();
            if (excludedKeys.contains(key(order.getId(), order.getScheduledDate())) && !finalStatus) {
                available.add(order);
            } else {
                // Las O/S completadas permanecen visibles en su semana aunque hayan sido retiradas.
                visibleScheduled.add(order);
            }
        }

        available.sort(Comparator
                .comparing(InternalServiceOrder::getScheduledDate, Comparator.nullsFirst(Comparator.naturalOrder()))
                .thenComparing(InternalServiceOrder::getInternalOrderNumber));

        return new ScheduleBoardResponse(startDate, endDate,
                mapOrders(visibleScheduled), mapOrders(available));
    }

    public void retirarDelTablero(Long orderId) {
        InternalServiceOrder order = buscar(orderId);
        if (order.getScheduledDate() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La O/S interna no tiene fecha programada y no está dentro del tablero");
        }
        if (esCancelada(order)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede retirar del tablero una O/S cancelada");
        }
        LocalDate date = order.getScheduledDate();
        if (!exclusionRepository.existsByInternalServiceOrder_IdAndExcludedDate(orderId, date)) {
            exclusionRepository.save(new InternalServiceOrderScheduleExclusion(order, date));
        auditLogService.registrar("PROGRAMACION", "OS_INTERNA", orderId, "REMOVED_FROM_BOARD",
                "Se retiró la O/S interna del tablero para la fecha " + date, date.toString(), null);
        }
    }

    public void incorporarAlTablero(Long orderId, LocalDate scheduledDate, String reason) {
        if (scheduledDate == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha de programación es obligatoria");
        }
        InternalServiceOrder order = buscar(orderId);
        if (esCancelada(order)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede incorporar una O/S cancelada al tablero");
        }
        LocalDate previousDate = order.getScheduledDate();
        order.setScheduledDate(scheduledDate);
        if (order.getStatus() == null || "Pendiente de programación".equalsIgnoreCase(order.getStatus().getName())
                || "Vencida".equalsIgnoreCase(order.getStatus().getName())) {
            statusRepository.findFirstByProcessType_CodeAndNameAndActiveTrue("OS_INTERNA", "Programada")
                .ifPresent(order::setStatus);
        }
        orderRepository.saveAndFlush(order);
        exclusionRepository.deleteAllByInternalServiceOrder_Id(orderId);
        if (!scheduledDate.equals(previousDate)) {
            String event = previousDate == null ? "PROGRAMACION_INICIAL" : "REPROGRAMACION";
            String normalizedReason = reason == null || reason.isBlank()
                    ? "Programación desde el tablero" : reason.trim();
            historyService.registrar(order, event, previousDate, scheduledDate, normalizedReason);
            auditLogService.registrar("PROGRAMACION", "OS_INTERNA", orderId, event,
                    normalizedReason, previousDate == null ? null : previousDate.toString(), scheduledDate.toString());
        }
    }

    private List<ScheduleOrderResponse> mapOrders(List<InternalServiceOrder> orders) {
        if (orders.isEmpty()) return List.of();
        List<Long> ids = orders.stream().map(InternalServiceOrder::getId).toList();
        var fclById = new java.util.HashMap<Long, InternalServiceOrderFcl>();
        for (InternalServiceOrderFcl detail : fclRepository.findAllByIdIn(ids)) {
            fclById.put(detail.getId(), detail);
        }
        var lclById = new java.util.HashMap<Long, InternalServiceOrderLcl>();
        for (InternalServiceOrderLcl detail : lclRepository.findAllByIdIn(ids)) {
            lclById.put(detail.getId(), detail);
        }

        return orders.stream().map(order -> {
            var client = order.getClient();
            var clientOrder = order.getClientServiceOrder();
            var origin = order.getOrigin();
            var destination = order.getDestination();
            var provider = order.getProvider();
            var status = order.getStatus();

            InternalServiceOrderFcl fcl = fclById.get(order.getId());
            InternalServiceOrderLcl lcl = lclById.get(order.getId());
            ScheduleFclDetailResponse fclResponse = fcl == null ? null : new ScheduleFclDetailResponse(
                    fcl.getContainerNumber(),
                    fcl.getCargoType() == null ? null : fcl.getCargoType().getName(),
                    fcl.getCubicMeters(),
                    fcl.getEmptyWarehouseLocation() == null ? null : fcl.getEmptyWarehouseLocation().getId(),
                    fcl.getEmptyWarehouseLocation() == null ? null : fcl.getEmptyWarehouseLocation().getName(),
                    fcl.getReturnDueDate(), fcl.getMemo());
            ScheduleLclDetailResponse lclResponse = lcl == null ? null : new ScheduleLclDetailResponse(
                    lcl.getPackages(), lcl.getWeightKg(), lcl.getCubicMeters());

            return new ScheduleOrderResponse(
                    order.getId(), order.getInternalOrderNumber(),
                    client == null ? null : client.getId(), client == null ? null : client.getBusinessName(),
                    clientOrder == null ? null : clientOrder.getId(),
                    clientOrder == null ? order.getClientOrderNumber() : clientOrder.getClientOrderNumber(),
                    order.getServiceType(), order.getReference(),
                    origin == null ? null : origin.getId(), origin == null ? null : origin.getName(),
                    destination == null ? null : destination.getId(), destination == null ? null : destination.getName(),
                    provider == null ? null : provider.getId(), provider == null ? null : provider.getBusinessName(),
                    order.getScheduledDate(), status == null ? null : status.getId(),
                    status == null ? null : status.getName(), order.getBillingStatus(), order.getObservations(),
                    fclResponse, lclResponse,
                    order.getVehicle()!=null?order.getVehicle().getId():resolveVehicleId(order.getAssignedVehiclePlateSnapshot()), order.getAssignedVehiclePlateSnapshot(),
                    order.getAssignedVehicleTypeSnapshot(), order.getAssignedTrailerPlateSnapshot(),
                    order.getAssignedDriver()!=null?order.getAssignedDriver().getId():resolveDriverId(order.getAssignedDriverUsernameSnapshot()), order.getAssignedDriverUsernameSnapshot(),
                    order.getAssignedDriverNameSnapshot(),
                    order.getClientSubclient()==null?null:order.getClientSubclient().getId(),
                    order.getClientSubclient()==null?null:order.getClientSubclient().getSubclient().getBusinessName(),
                    order.getAppliedRatePrice(), order.getAppliedRateCurrency(), order.getAppliedRateBillingUnit());
        }).toList();
    }


    /**
     * Resuelve los identificadores actuales a partir de las fotografías históricas
     * cuando la relación JPA quedó nula. Esto permite que el tablero seleccione
     * la unidad/chofer existentes sin perder el dato histórico.
     */
    private Long resolveVehicleId(String plate) {
        if (plate == null || plate.isBlank()) return null;
        return vehicleRepository.findByPlateIgnoreCase(plate.trim())
                .map(v -> v.getId()).orElse(null);
    }

    private Long resolveDriverId(String username) {
        if (username == null || username.isBlank()) return null;
        return driverRepository.findByUserUsername(username.trim())
                .map(d -> d.getId()).orElse(null);
    }

    private InternalServiceOrder buscar(Long id) {
        return orderRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "O/S interna no encontrada"));
    }

    private boolean esCancelada(InternalServiceOrder order) {
        return order.getStatus() != null && "Cancelada".equalsIgnoreCase(order.getStatus().getName());
    }

    private void validarPeriodo(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null || endDate.isBefore(startDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Debe indicar un rango válido: startDate y endDate");
        }
    }

    private String key(Long orderId, LocalDate date) {
        return orderId + "|" + date;
    }

    public record ScheduleBoardResponse(LocalDate startDate, LocalDate endDate,
            List<ScheduleOrderResponse> scheduled, List<ScheduleOrderResponse> available) {}

    public record ScheduleGlobalSummaryResponse(long pending, long programmed,
            long inExecution, long overdue, long completed) {}
}
