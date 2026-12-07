package com.lmoving.intranet.osinterna;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import com.lmoving.intranet.audit.AuditLogService;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.lmoving.intranet.cargotype.CargoType;
import com.lmoving.intranet.cargotype.repository.CargoTypeRepository;
import com.lmoving.intranet.client.Client;
import com.lmoving.intranet.client.Location;
import com.lmoving.intranet.client.ClientSubclient;
import com.lmoving.intranet.client.ClientSubclientLocation;
import com.lmoving.intranet.client.LocationUsageType;
import com.lmoving.intranet.client.repository.ClientRepository;
import com.lmoving.intranet.client.repository.LocationRepository;
import com.lmoving.intranet.client.repository.ClientSubclientLocationRepository;
import com.lmoving.intranet.client.repository.ClientSubclientRepository;
import com.lmoving.intranet.oscliente.ClientServiceOrder;
import com.lmoving.intranet.oscliente.ClientServiceOrderRepository;
import com.lmoving.intranet.oscliente.ClientServiceOrderFclQuantityRepository;
import com.lmoving.intranet.oscliente.ClientServiceOrderLclQuantityRepository;
import com.lmoving.intranet.status.Status;
import com.lmoving.intranet.status.StatusRepository;
import com.lmoving.intranet.provider.Provider;
import com.lmoving.intranet.provider.repository.ProviderRepository;
import com.lmoving.intranet.operation.Operation;
import com.lmoving.intranet.operation.OperationRepository;
import com.lmoving.intranet.activity.OperationActivityService;
import com.lmoving.intranet.vehicle.Vehicle;
import com.lmoving.intranet.vehicle.VehicleRepository;
import com.lmoving.intranet.vehicle.VehicleCouplingRepository;
import com.lmoving.intranet.vehicle.VehicleType;
import com.lmoving.intranet.driver.Driver;
import com.lmoving.intranet.driver.DriverRepository;

import jakarta.persistence.EntityManager;

@Service
@Transactional
public class InternalServiceOrderService {
    private static final String PROCESS = "OS_INTERNA";
    @Autowired
    private AuditLogService auditLogService;
    @Autowired
    private com.lmoving.intranet.rates.service.RateManagementService rateManagementService;
    private final InternalServiceOrderRepository repository;
    private final InternalServiceOrderFclRepository fclRepository;
    private final InternalServiceOrderLclRepository lclRepository;
    private final ClientRepository clientRepository;
    private final ClientServiceOrderRepository clientOrderRepository;
    private final ClientServiceOrderFclQuantityRepository clientFclQuantityRepository;
    private final ClientServiceOrderLclQuantityRepository clientLclQuantityRepository;
    private final LocationRepository locationRepository;
    private final ClientSubclientLocationRepository clientSubclientLocationRepository;
    private final ClientSubclientRepository clientSubclientRepository;
    private final CargoTypeRepository cargoTypeRepository;
    private final StatusRepository statusRepository;
    private final ProviderRepository providerRepository;
    private final EntityManager entityManager;
    private final com.lmoving.intranet.osinterna.schedule.InternalServiceOrderScheduleHistoryService scheduleHistoryService;
    private final com.lmoving.intranet.osinterna.schedule.InternalServiceOrderScheduleHistoryRepository historyRepository;
    private final com.lmoving.intranet.osinterna.schedule.InternalServiceOrderScheduleExclusionRepository exclusionRepository;
    private final com.lmoving.intranet.requirement.OperationRequirementRepository requirementRepository;
    private final OperationRepository operationRepository;
    private final OperationActivityService operationActivityService;
    private final VehicleRepository vehicleRepository;
    private final VehicleCouplingRepository vehicleCouplingRepository;
    private final DriverRepository driverRepository;

    public InternalServiceOrderService(InternalServiceOrderRepository repository,
            InternalServiceOrderFclRepository fclRepository,
            InternalServiceOrderLclRepository lclRepository, ClientRepository clientRepository,
            ClientServiceOrderRepository clientOrderRepository,
            ClientServiceOrderFclQuantityRepository clientFclQuantityRepository,
            ClientServiceOrderLclQuantityRepository clientLclQuantityRepository, LocationRepository locationRepository,
            ClientSubclientLocationRepository clientSubclientLocationRepository,
            ClientSubclientRepository clientSubclientRepository,
            CargoTypeRepository cargoTypeRepository, StatusRepository statusRepository,
            ProviderRepository providerRepository, EntityManager entityManager,
            com.lmoving.intranet.osinterna.schedule.InternalServiceOrderScheduleHistoryService scheduleHistoryService,
            com.lmoving.intranet.osinterna.schedule.InternalServiceOrderScheduleHistoryRepository historyRepository,
            com.lmoving.intranet.osinterna.schedule.InternalServiceOrderScheduleExclusionRepository exclusionRepository,
            com.lmoving.intranet.requirement.OperationRequirementRepository requirementRepository,
            OperationRepository operationRepository, OperationActivityService operationActivityService,
            VehicleRepository vehicleRepository, VehicleCouplingRepository vehicleCouplingRepository,
            DriverRepository driverRepository) {
        this.repository = repository;
        this.fclRepository = fclRepository;
        this.lclRepository = lclRepository;
        this.clientRepository = clientRepository;
        this.clientOrderRepository = clientOrderRepository;
        this.clientFclQuantityRepository = clientFclQuantityRepository;
        this.clientLclQuantityRepository = clientLclQuantityRepository;
        this.locationRepository = locationRepository;
        this.clientSubclientLocationRepository = clientSubclientLocationRepository;
        this.clientSubclientRepository = clientSubclientRepository;
        this.cargoTypeRepository = cargoTypeRepository;
        this.statusRepository = statusRepository;
        this.providerRepository = providerRepository;
        this.entityManager = entityManager;
        this.scheduleHistoryService = scheduleHistoryService;
        this.historyRepository = historyRepository;
        this.exclusionRepository = exclusionRepository;
        this.requirementRepository = requirementRepository;
        this.operationRepository = operationRepository;
        this.operationActivityService = operationActivityService;
        this.vehicleRepository = vehicleRepository;
        this.vehicleCouplingRepository = vehicleCouplingRepository;
        this.driverRepository = driverRepository;
    }

    @Transactional(readOnly = true)
    public List<InternalServiceOrderResponse> listar(Long clientId) {
        List<InternalServiceOrder> rows = clientId == null ? repository.findAllByOrderByCreatedAtDesc()
                : repository.findAllByClient_IdOrderByCreatedAtDesc(clientId);
        return rows.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public InternalServiceOrderResponse obtener(Long id) {
        return toResponse(buscar(id));
    }

    public List<InternalServiceOrderResponse> crearLote(List<InternalServiceOrderRequest> requests) {
        if (requests == null || requests.isEmpty())
            throw new IllegalArgumentException("Debes incluir al menos una O/S interna para generar");
        if (requests.size() > 100)
            throw new IllegalArgumentException("No se pueden generar más de 100 O/S internas en una sola operación");
        return requests.stream().map(this::crear).toList();
    }

    public InternalServiceOrderResponse crear(InternalServiceOrderRequest request) {
        Client client = clienteActivo(request.clientId());
        ClientServiceOrder clientOrder = validarOrdenCliente(request, client);
        ClientSubclient clientSubclient = resolverSubcliente(request.clientSubclientId(), client);
        boolean firstForOperation = clientOrder != null && clientOrder.getOperation() != null
                && !repository.existsByClientServiceOrder_Id(clientOrder.getId());
        validarTipoYDetalles(request);
        validarDistribucion(request, clientOrder, null);
        Location origin = locationActiva(request.originLocationId(), "Origen");
        Location destination = locationActiva(request.destinationLocationId(), "Destino");
        validarUbicaciones(origin, destination);
        validarUbicacionesDeSubcliente(clientOrder, client, origin, destination);
        Status status = request.statusId() == null
                ? statusRepository.findFirstByProcessType_CodeAndNameAndActiveTrue(PROCESS,
                        request.scheduledDate() == null ? "Pendiente de programación" : "Programada").orElse(null)
                : validarEstado(request.statusId());
        Provider provider = resolverProveedor(request.providerId(), null);
        String clientOrderNumber = resolverNumeroOrdenCliente(request.clientOrderNumber(), clientOrder);
        InternalServiceOrder order = new InternalServiceOrder();
        aplicarDatosPrincipales(order, request, client, clientOrder, origin, destination, status, provider,
                clientOrderNumber, clientSubclient);
        aplicarVehiculo(order, request.vehicleId(), request.driverId());
        InternalServiceOrder saved = repository.saveAndFlush(order);
        entityManager.refresh(saved);
        if (saved.getScheduledDate() != null)
            scheduleHistoryService.registrar(saved, "PROGRAMACION_INICIAL", null, saved.getScheduledDate(),
                    razon(request.scheduleReason(), "Programación inicial al crear la O/S interna"));
        guardarDetalle(saved, request);
        aplicarFotografiaTarifa(saved, request, client);
        repository.saveAndFlush(saved);
        InternalServiceOrderResponse response = toResponse(saved);
        auditLogService.registrar("OS_INTERNA", "OS_INTERNA", saved.getId(), "CREATED",
                "Se creó la O/S interna " + saved.getInternalOrderNumber(), null, response.toString());
        if (firstForOperation)
            cambiarOperacionAProgramacion(clientOrder.getOperation());
        return response;
    }

    private void cambiarOperacionAProgramacion(Operation operation) {
        Operation managed = operationRepository.findById(operation.getId())
                .orElseThrow(() -> notFound("Operación asociada no encontrada"));
        String previous = managed.getStatus() == null ? null : managed.getStatus().getName();
        if ("En programación".equalsIgnoreCase(previous))
            return;
        Status next = statusRepository.findFirstByProcessType_CodeAndNameAndActiveTrue("OPERACION", "En programación")
                .orElseThrow(() -> new IllegalStateException("No existe el estado En programación para OPERACION"));
        managed.setStatus(next);
        operationRepository.saveAndFlush(managed);
        String current = next.getName();
        operationActivityService.registrar(managed.getId(), "STATUS_CHANGED", "OPERACION", managed.getId(),
                "La operación pasó automáticamente a En programación al generar su primera O/S interna", previous,
                current);
        auditLogService.registrar("OPERACIONES", "OPERACION", managed.getId(), "STATUS_CHANGED",
                "La operación pasó automáticamente a En programación al generar su primera O/S interna", previous,
                current);
    }

    public InternalServiceOrderResponse actualizar(Long id, InternalServiceOrderRequest request) {
        InternalServiceOrder order = buscar(id);
        String oldSnapshot = toResponse(order).toString();
        java.time.LocalDate previousScheduledDate = order.getScheduledDate();
        String previousStatusName = order.getStatus() == null ? null : order.getStatus().getName();
        if (!order.getServiceType().equals(request.serviceType()))
            throw new IllegalArgumentException("No se puede cambiar el tipo de servicio de una O/S interna existente");
        if (order.getClientServiceOrder() != null
                && !order.getClientServiceOrder().getId().equals(request.clientServiceOrderId()))
            clientOrderRepository.findByIdForUpdate(order.getClientServiceOrder().getId())
                    .orElseThrow(() -> notFound("O/S del cliente anterior no encontrada"));
        Client client = clienteActivo(request.clientId());
        ClientServiceOrder clientOrder = validarOrdenCliente(request, client);
        ClientSubclient clientSubclient = resolverSubcliente(request.clientSubclientId(), client);
        validarTipoYDetalles(request);
        validarDistribucion(request, clientOrder, id);
        Location origin = locationActiva(request.originLocationId(), "Origen");
        Location destination = locationActiva(request.destinationLocationId(), "Destino");
        validarUbicaciones(origin, destination);
        validarUbicacionesDeSubcliente(clientOrder, client, origin, destination);
        Status status = validarEstado(request.statusId());
        Provider provider = resolverProveedor(request.providerId(), order.getProvider());
        String clientOrderNumber = resolverNumeroOrdenCliente(request.clientOrderNumber(), clientOrder);
        aplicarDatosPrincipales(order, request, client, clientOrder, origin, destination, status, provider,
                clientOrderNumber, clientSubclient);
        aplicarVehiculo(order, request.vehicleId(), request.driverId());
        repository.saveAndFlush(order);
        boolean dateChanged = !java.util.Objects.equals(
                previousScheduledDate,
                order.getScheduledDate());

        boolean wasCancelled = "Cancelada".equalsIgnoreCase(previousStatusName);

        boolean isNowCancelled = order.getStatus() != null
                && "Cancelada".equalsIgnoreCase(order.getStatus().getName());

        // Registrar reactivación
        if (wasCancelled && !isNowCancelled) {
            scheduleHistoryService.registrar(
                    order,
                    "REACTIVACION",
                    previousScheduledDate,
                    previousScheduledDate,
                    razon(request.scheduleReason(), "Reactivación de O/S interna"));
        }

        // Registrar programación inicial o reprogramación
        if (dateChanged) {
            String event = previousScheduledDate == null
                    ? "PROGRAMACION_INICIAL"
                    : "REPROGRAMACION";

            scheduleHistoryService.registrar(
                    order,
                    event,
                    previousScheduledDate,
                    order.getScheduledDate(),
                    razon(
                            request.scheduleReason(),
                            previousScheduledDate == null
                                    ? "Programación inicial mediante actualización"
                                    : "Reprogramación mediante actualización"));
        }
        // Los detalles son progresivos: si se omite el objeto detail, se conserva el
        // detalle actual.
        guardarDetalle(order, request);
        aplicarFotografiaTarifa(order, request, client);
        repository.saveAndFlush(order);
        InternalServiceOrderResponse response = toResponse(order);
        auditLogService.registrar("OS_INTERNA", "OS_INTERNA", order.getId(), "UPDATED",
                "Se actualizaron los datos de la O/S interna " + order.getInternalOrderNumber(),
                oldSnapshot, response.toString());
        return response;
    }

    private Provider resolverProveedor(Long providerId, Provider current) {
        if (providerId == null)
            return null;
        if (current != null && current.getId().equals(providerId))
            return current;
        Provider provider = providerRepository.findById(providerId)
                .orElseThrow(() -> notFound("Proveedor no encontrado"));
        if (!provider.isActive())
            throw new IllegalArgumentException("No se puede asignar un proveedor inactivo a una O/S interna");
        return provider;
    }

    private Client clienteActivo(Long clientId) {
        Client client = clientRepository.findById(clientId).orElseThrow(() -> notFound("Cliente no encontrado"));
        if (!client.isActive())
            throw new IllegalArgumentException("El cliente está inactivo");
        return client;
    }

    private ClientServiceOrder validarOrdenCliente(InternalServiceOrderRequest request, Client client) {
        if (request.clientServiceOrderId() == null)
            return null;
        ClientServiceOrder clientOrder = clientOrderRepository.findByIdForUpdate(request.clientServiceOrderId())
                .orElseThrow(() -> notFound("O/S del cliente no encontrada"));
        if (!clientOrder.isActive())
            throw new IllegalArgumentException(
                    "La O/S del cliente está inactiva y no puede recibir nuevas distribuciones");
        if (!clientOrder.getClient().getId().equals(client.getId()))
            throw new IllegalArgumentException("La O/S del cliente pertenece a otro cliente");
        if (!clientOrder.getServiceType().equals(request.serviceType()))
            throw new IllegalArgumentException("El tipo de servicio debe coincidir con la O/S del cliente");
        return clientOrder;
    }

    private String resolverNumeroOrdenCliente(String supplied, ClientServiceOrder clientOrder) {
        String normalized = normalizar(supplied);
        if (clientOrder != null) {
            String linked = normalizar(clientOrder.getClientOrderNumber());
            if (normalized != null && !normalized.equals(linked))
                throw new IllegalArgumentException("El número de O/S cliente debe coincidir con la O/S vinculada");
            return linked;
        }
        if (normalized == null)
            throw new IllegalArgumentException(
                    "El número de O/S cliente es obligatorio cuando no se vincula una O/S cliente");
        return normalized;
    }

    private void validarTipoYDetalles(InternalServiceOrderRequest request) {
        if (request.fclDetail() != null && !"FCL".equals(request.serviceType()))
            throw new IllegalArgumentException("El detalle FCL solo corresponde a una O/S interna FCL");
        if (request.lclDetail() != null && !"LCL".equals(request.serviceType()))
            throw new IllegalArgumentException("El detalle LCL solo corresponde a una O/S interna LCL");
    }

    private void validarDistribucion(InternalServiceOrderRequest request, ClientServiceOrder clientOrder,
            Long excludeId) {
        if (clientOrder == null)
            return; // Las O/S independientes no consumen saldo.
        if ("FCL".equals(request.serviceType())) {
            Long cargoTypeId = request.fclDetail() != null ? request.fclDetail().cargoTypeId() : null;
            if (request.fclDetail() == null && cargoTypeId == null && excludeId != null)
                cargoTypeId = fclRepository.findById(excludeId)
                        .map(d -> d.getCargoType() == null ? null : d.getCargoType().getId()).orElse(null);
            if (cargoTypeId == null)
                return; // Captura progresiva: aún no hay cantidad asignable.
            final Long selectedCargoTypeId = cargoTypeId;
            var requested = clientFclQuantityRepository
                    .findAllByClientServiceOrder_IdOrderByCargoType_NameAsc(clientOrder.getId())
                    .stream().filter(q -> q.getCargoType().getId().equals(selectedCargoTypeId)).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "El tipo de contenedor no está solicitado en la O/S cliente vinculada"));
            long distributed = fclRepository.countDistributedByCargoType(clientOrder.getId(), selectedCargoTypeId,
                    excludeId);
            if (distributed + 1 > requested.getTotalQuantity())
                throw new IllegalArgumentException(
                        "La distribución supera la cantidad solicitada para este tipo de contenedor. Saldo disponible: "
                                + (requested.getTotalQuantity() - distributed));
        } else {
            Integer packages = request.lclDetail() != null ? request.lclDetail().packages() : null;
            if (request.lclDetail() == null && packages == null && excludeId != null)
                packages = lclRepository.findById(excludeId).map(InternalServiceOrderLcl::getPackages).orElse(null);
            if (packages == null)
                return; // Los bultos pueden completarse posteriormente.
            var requested = clientLclQuantityRepository.findById(clientOrder.getId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "La O/S cliente vinculada no tiene cantidad LCL configurada"));
            long distributed = lclRepository.sumDistributedPackages(clientOrder.getId(), excludeId);
            if (distributed + packages > requested.getTotalPackages())
                throw new IllegalArgumentException(
                        "La distribución supera la cantidad de bultos solicitada. Saldo disponible: "
                                + (requested.getTotalPackages() - distributed));
        }
    }

    public InternalServiceOrderResponse asignarVehiculo(Long id, Long vehicleId, Long driverId) {
        InternalServiceOrder order = buscar(id);
        String previous = order.getAssignedVehicleTypeSnapshot() == null
                ? null
                : order.getAssignedVehicleTypeSnapshot() + " " + order.getAssignedVehiclePlateSnapshot()
                        + (order.getAssignedTrailerPlateSnapshot() == null ? ""
                                : " / Carreta " + order.getAssignedTrailerPlateSnapshot())
                        + (order.getAssignedDriverNameSnapshot() == null ? ""
                                : " / Chofer " + order.getAssignedDriverNameSnapshot());

        aplicarVehiculo(order, vehicleId, driverId);
        InternalServiceOrder saved = repository.saveAndFlush(order);

        String current = saved.getAssignedVehicleTypeSnapshot() == null
                ? null
                : saved.getAssignedVehicleTypeSnapshot() + " " + saved.getAssignedVehiclePlateSnapshot()
                        + (saved.getAssignedTrailerPlateSnapshot() == null ? ""
                                : " / Carreta " + saved.getAssignedTrailerPlateSnapshot())
                        + (saved.getAssignedDriverNameSnapshot() == null ? ""
                                : " / Chofer " + saved.getAssignedDriverNameSnapshot());
        auditLogService.registrar("PROGRAMACION", "OS_INTERNA", saved.getId(), "VEHICLE_ASSIGNED",
                vehicleId == null ? "Se retiró el vehículo de la O/S interna"
                        : "Se asignó o cambió el vehículo y chofer de la O/S interna",
                previous, current);
        return toResponse(saved);
    }

    public InternalServiceOrderResponse cambiarEstado(Long id, Long statusId, String reason) {
        InternalServiceOrder order = buscar(id);
        Status target = statusRepository.findByIdAndProcessType_CodeAndActiveTrue(statusId, PROCESS)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "El estado seleccionado no existe, está inactivo o no corresponde a O/S interna"));
        if (target.isAutoTransition())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Este estado se asigna automáticamente y no puede seleccionarse manualmente");
        if ("Programada".equalsIgnoreCase(target.getName()) && order.getScheduledDate() == null)
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Para pasar a Programada primero debe asignar una fecha en el planificador");
        String previous = order.getStatus() == null ? null : order.getStatus().getName();
        if (target.getId().equals(order.getStatus() == null ? null : order.getStatus().getId()))
            return toResponse(order);
        order.setStatus(target);
        InternalServiceOrder saved = repository.saveAndFlush(order);
        String normalizedReason = reason == null || reason.isBlank() ? "Cambio de estado desde el planificador"
                : reason.trim();
        auditLogService.registrar("PROGRAMACION", "OS_INTERNA", saved.getId(), "STATUS_CHANGED",
                normalizedReason, previous, target.getName());
        return toResponse(saved);
    }

    public InternalServiceOrderResponse cambiarActivo(Long id, boolean active) {
        InternalServiceOrder order = buscar(id);
        boolean previous = order.isActive();
        order.setActive(active);
        InternalServiceOrder saved = repository.saveAndFlush(order);
        auditLogService.registrar("OS_INTERNA", "OS_INTERNA", saved.getId(), active ? "ACTIVATED" : "DEACTIVATED",
                active ? "Se activó la O/S interna" : "Se desactivó la O/S interna",
                Boolean.toString(previous), Boolean.toString(active));
        return toResponse(saved);
    }

    public void eliminar(Long id) {
        InternalServiceOrder order = buscar(id);
        if (order.getScheduledDate() != null || historyRepository.existsByInternalServiceOrder_Id(id)
                || exclusionRepository.existsByInternalServiceOrder_Id(id)
                || requirementRepository.existsByInternalServiceOrder_Id(id))
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede eliminar: la O/S interna tiene programación, historial o requisitos asociados. Desactívela para conservar la trazabilidad.");
        auditLogService.registrar("OS_INTERNA", "OS_INTERNA", id, "DELETED",
                "Se eliminó la O/S interna " + order.getInternalOrderNumber(), toResponse(order).toString(), null);
        repository.delete(order);
        repository.flush();
    }

    public InternalServiceOrderResponse cancelar(Long id) {
        InternalServiceOrder order = buscar(id);
        if (order.getClientServiceOrder() != null)
            clientOrderRepository.findByIdForUpdate(order.getClientServiceOrder().getId())
                    .orElseThrow(() -> notFound("O/S del cliente no encontrada"));
        Status cancelled = statusRepository.findFirstByProcessType_CodeAndNameAndActiveTrue(PROCESS, "Cancelada")
                .orElseThrow(() -> new IllegalStateException(
                        "No existe el estado Cancelada para OS_INTERNA; verifica la migración V25"));
        String previousStatusName = order.getStatus() == null ? null : order.getStatus().getName();
        order.setStatus(cancelled);
        repository.saveAndFlush(order);
        if (!"Cancelada".equalsIgnoreCase(previousStatusName))
            scheduleHistoryService.registrar(order, "CANCELACION", order.getScheduledDate(), null,
                    "Cancelación de O/S interna");
        InternalServiceOrderResponse response = toResponse(order);
        auditLogService.registrar("OS_INTERNA", "OS_INTERNA", order.getId(), "CANCELLED",
                "Se canceló la O/S interna", previousStatusName,
                order.getStatus() == null ? null : order.getStatus().getName());
        return response;
    }

    public DistributionResponse obtenerDistribucion(Long clientOrderId) {
        ClientServiceOrder clientOrder = clientOrderRepository.findById(clientOrderId)
                .orElseThrow(() -> notFound("O/S del cliente no encontrada"));
        if ("FCL".equals(clientOrder.getServiceType())) {
            var rows = clientFclQuantityRepository.findAllByClientServiceOrder_IdOrderByCargoType_NameAsc(clientOrderId)
                    .stream().map(q -> {
                        long distributed = fclRepository.countDistributedByCargoType(clientOrderId,
                                q.getCargoType().getId(), null);
                        return new FclBalance(q.getCargoType().getId(), q.getCargoType().getName(),
                                q.getTotalQuantity(), distributed, (long) q.getTotalQuantity() - distributed);
                    }).toList();
            return new DistributionResponse(clientOrderId, clientOrder.getClientOrderNumber(), "FCL", rows, null, null,
                    null);
        }
        var requested = clientLclQuantityRepository.findById(clientOrderId).orElse(null);
        int total = requested == null ? 0 : requested.getTotalPackages();
        long distributed = lclRepository.sumDistributedPackages(clientOrderId, null);
        return new DistributionResponse(clientOrderId, clientOrder.getClientOrderNumber(), "LCL", List.of(), total,
                distributed, total - (int) distributed);
    }

    public record FclBalance(Long cargoTypeId, String cargoTypeName, Integer requested, long distributed,
            long available) {
    }

    public record DistributionResponse(Long clientServiceOrderId, String clientOrderNumber, String serviceType,
            List<FclBalance> fcl, Integer requestedPackages, Long distributedPackages, Integer availablePackages) {
    }

    private void validarUbicaciones(Location origin, Location destination) {
        if (origin.getId().equals(destination.getId()))
            throw new IllegalArgumentException("El origen y destino no pueden ser la misma ubicación");
    }

    private void validarUbicacionesDeSubcliente(ClientServiceOrder clientOrder, Client client,
            Location origin, Location destination) {
        // Las operaciones sin subcliente conservan el uso del catálogo general de
        // ubicaciones.
        if (clientOrder == null || clientOrder.getOperation() == null
                || clientOrder.getOperation().getClientSubclient() == null) {
            return;
        }

        ClientSubclient relation = clientOrder.getOperation().getClientSubclient();
        if (!relation.isActive()) {
            throw new IllegalArgumentException("La relación entre clientes está inactiva");
        }
        if (!relation.getClient().getId().equals(client.getId())
                && !relation.getSubclient().getId().equals(client.getId())) {
            throw new IllegalArgumentException(
                    "La relación entre clientes no corresponde al cliente de la O/S interna");
        }

        validarUsoUbicacion(relation.getId(), origin, "Origen",
                LocationUsageType.RECOJO, LocationUsageType.AMBOS);
        validarUsoUbicacion(relation.getId(), destination, "Destino",
                LocationUsageType.ENTREGA, LocationUsageType.AMBOS);
    }

    private void validarUsoUbicacion(Long relationId, Location location, String label,
            LocationUsageType required, LocationUsageType alternative) {
        ClientSubclientLocation association = clientSubclientLocationRepository
                .findByClientSubclient_IdAndLocation_Id(relationId, location.getId())
                .filter(ClientSubclientLocation::isActive)
                .orElseThrow(() -> new IllegalArgumentException(
                        label + " no está asociada a la relación cliente-subcliente o su asociación está inactiva"));

        LocationUsageType usage = association.getUsageType();
        if (usage != required && usage != alternative) {
            throw new IllegalArgumentException(label + " no tiene un uso permitido para esta operación");
        }
    }

    private ClientSubclient resolverSubcliente(Long relationId, Client client) {
        if (relationId == null)
            return null;
        ClientSubclient relation = clientSubclientRepository.findById(relationId)
                .orElseThrow(() -> notFound("Relación cliente-subcliente no encontrada"));
        if (!relation.isActive())
            throw new IllegalArgumentException("La relación entre clientes está inactiva");
        if (!relation.getClient().getId().equals(client.getId())
                && !relation.getSubclient().getId().equals(client.getId()))
            throw new IllegalArgumentException("La relación no corresponde al cliente seleccionado");
        return relation;
    }

    private Status validarEstado(Long statusId) {
        return statusId == null ? null
                : statusRepository.findByIdAndProcessType_CodeAndActiveTrue(statusId, PROCESS)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "El estado no existe, está inactivo o no pertenece a OS_INTERNA"));
    }

    private void aplicarDatosPrincipales(InternalServiceOrder order, InternalServiceOrderRequest request, Client client,
            ClientServiceOrder clientOrder, Location origin, Location destination, Status status, Provider provider,
            String clientOrderNumber, ClientSubclient clientSubclient) {
        order.setClient(client);
        order.setClientServiceOrder(clientOrder);
        order.setClientSubclient(clientSubclient);
        order.setClientOrderNumber(clientOrderNumber);
        order.setServiceType(request.serviceType());
        order.setReference(normalizar(request.reference()));
        order.setOrigin(origin);
        order.setDestination(destination);
        order.setProvider(provider);
        order.setScheduledDate(request.scheduledDate());
        order.setStatus(status);
        order.setBillingStatus(request.billingStatus() == null ? "PENDIENTE" : request.billingStatus());
        order.setObservations(normalizar(request.observations()));
    }

    private void aplicarFotografiaTarifa(InternalServiceOrder order, InternalServiceOrderRequest request,
            Client client) {
        InternalServiceOrderRequest.RateApplication applied = request.rateApplication();
        // La omisión conserva la fotografía anterior durante ediciones de otros datos.
        if (applied == null)
            return;
        if (applied.destinationZoneId() == null)
            throw new IllegalArgumentException("La tarifa de transporte requiere una zona de destino.");
        java.time.LocalDate serviceDate = applied.serviceDate() != null ? applied.serviceDate()
                : (request.scheduledDate() != null ? request.scheduledDate() : java.time.LocalDate.now());
        com.lmoving.intranet.rates.dto.RateQuoteRequest quoteRequest = new com.lmoving.intranet.rates.dto.RateQuoteRequest(
                "TRANSPORTE", null, client.getId(), applied.destinationZoneId(), applied.originZoneId(),
                applied.operationType(), applied.cargoTypeId(), applied.weightKg(), applied.volumeM3(), serviceDate);
        com.lmoving.intranet.rates.dto.RateQuoteResponse quote = rateManagementService.quote(quoteRequest);
        if (quote.rateRuleId() == null || quote.price() == null)
            throw new IllegalArgumentException(
                    "No existe una tarifa de transporte vigente para las condiciones de la O/S interna.");
        order.setAppliedRateRuleId(quote.rateRuleId());
        order.setAppliedRateType("TRANSPORTE");
        order.setAppliedRateBillingUnit(quote.billingUnit());
        order.setAppliedRatePrice(quote.price());
        order.setAppliedRateCurrency(quote.currency());
        order.setAppliedRateServiceDate(serviceDate);
        order.setAppliedRateMatchLevel(quote.matchLevel());
        order.setAppliedRateClientName(client.getBusinessName());
        order.setAppliedRateDestinationZoneName(quote.destinationZoneName());
        order.setAppliedRateOperationType(applied.operationType());
        order.setAppliedRateWeightKg(applied.weightKg());
        order.setAppliedRateVolumeM3(applied.volumeM3());
        Long cargoTypeId = applied.cargoTypeId();
        order.setAppliedRateCargoTypeName(cargoTypeId == null ? null
                : cargoTypeRepository.findById(cargoTypeId)
                        .map(CargoType::getName).orElse(null));
    }

    private void guardarDetalle(InternalServiceOrder saved, InternalServiceOrderRequest request) {
        if (request.fclDetail() != null) {
            InternalServiceOrderRequest.FclDetail d = request.fclDetail();
            InternalServiceOrderFcl detail = fclRepository.findById(saved.getId())
                    .orElseGet(() -> new InternalServiceOrderFcl(saved));
            detail.setContainerNumber(normalizar(d.containerNumber()));
            detail.setMemo(normalizar(d.memo()));
            detail.setCubicMeters(d.cubicMeters());
            detail.setReturnDueDate(d.returnDueDate());
            if (d.cargoTypeId() != null) {
                CargoType type = cargoTypeRepository.findById(d.cargoTypeId())
                        .orElseThrow(() -> notFound("Tipo de contenedor no encontrado"));
                if (!type.isActive() || !type.isContainer())
                    throw new IllegalArgumentException("El tipo seleccionado no es un contenedor activo");
                detail.setCargoType(type);
            } else
                detail.setCargoType(null);
            detail.setEmptyWarehouseLocation(d.emptyWarehouseLocationId() == null ? null
                    : locationActiva(d.emptyWarehouseLocationId(), "Almacén de vacíos"));
            fclRepository.save(detail);
        }
        if (request.lclDetail() != null) {
            InternalServiceOrderRequest.LclDetail d = request.lclDetail();
            InternalServiceOrderLcl detail = lclRepository.findById(saved.getId())
                    .orElseGet(() -> new InternalServiceOrderLcl(saved));
            detail.setPackages(d.packages());
            detail.setWeightKg(d.weightKg());
            detail.setCubicMeters(d.cubicMeters());
            lclRepository.save(detail);
        }
    }

    private Location locationActiva(Long id, String label) {
        Location l = locationRepository.findById(id).orElseThrow(() -> notFound(label + " no encontrado"));
        if (!l.isActive())
            throw new IllegalArgumentException(label + " está inactivo");
        return l;
    }

    private InternalServiceOrder buscar(Long id) {
        return repository.findById(id).orElseThrow(() -> notFound("O/S interna no encontrada"));
    }

    private ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }

    private String normalizar(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private String razon(String supplied, String fallback) {
        return supplied == null || supplied.isBlank() ? fallback : supplied.trim();
    }

    private void aplicarVehiculo(InternalServiceOrder order, Long vehicleId, Long driverId) {
        if (vehicleId == null) {
            if (driverId != null)
                throw new IllegalArgumentException("No se puede asignar un chofer sin seleccionar un vehículo");
            order.setVehicle(null);
            order.setAssignedVehiclePlateSnapshot(null);
            order.setAssignedVehicleTypeSnapshot(null);
            order.setAssignedTrailerPlateSnapshot(null);
            order.setAssignedDriver(null);
            order.setAssignedDriverUsernameSnapshot(null);
            order.setAssignedDriverNameSnapshot(null);
            return;
        }
        Vehicle vehicle = vehicleRepository.findById(vehicleId).orElseThrow(() -> notFound("Vehículo no encontrado"));
        if (!vehicle.isActive())
            throw new IllegalArgumentException("No se puede asignar un vehículo inactivo");
        if (vehicle.getType() == VehicleType.CARRETA)
            throw new IllegalArgumentException(
                    "Una carreta no se asigna directamente; debe asignarse el tracto correspondiente");
        String trailerPlate = null;
        if (vehicle.getType() == VehicleType.TRACTO) {
            var coupling = vehicleCouplingRepository
                    .findFirstByTractor_IdAndEndAtIsNullOrderByStartAtDesc(vehicle.getId())
                    .orElseThrow(
                            () -> new IllegalArgumentException("El tracto no tiene una carreta acoplada actualmente"));
            trailerPlate = coupling.getTrailer().getPlate();
        }

        Driver selectedDriver = null;
        if (driverId != null) {
            selectedDriver = driverRepository.findById(driverId).orElseThrow(() -> notFound("Chofer no encontrado"));
            if (!selectedDriver.isActive() || selectedDriver.getUser() == null || !selectedDriver.getUser().isActive())
                throw new IllegalArgumentException("El chofer seleccionado debe estar activo");
        }

        order.setVehicle(vehicle);
        order.setAssignedVehiclePlateSnapshot(vehicle.getPlate());
        order.setAssignedVehicleTypeSnapshot(vehicle.getType().name());
        order.setAssignedTrailerPlateSnapshot(trailerPlate);
        order.setAssignedDriver(selectedDriver);
        order.setAssignedDriverUsernameSnapshot(selectedDriver == null ? null : selectedDriver.getUser().getUsername());
        order.setAssignedDriverNameSnapshot(selectedDriver == null ? null
                : (selectedDriver.getUser().getFirstName() + " " + selectedDriver.getUser().getLastName()).trim());
    }

    private InternalServiceOrderResponse toResponse(InternalServiceOrder o) {
        Object detail = null;
        if ("FCL".equals(o.getServiceType()))
            detail = fclRepository.findById(o.getId())
                    .map(d -> new FclResponse(d.getContainerNumber(),
                            d.getCargoType() == null ? null : d.getCargoType().getId(),
                            d.getCargoType() == null ? null : d.getCargoType().getName(), d.getCubicMeters(),
                            d.getEmptyWarehouseLocation() == null ? null : d.getEmptyWarehouseLocation().getId(),
                            d.getReturnDueDate(), d.getMemo()))
                    .orElse(null);
        else
            detail = lclRepository.findById(o.getId())
                    .map(d -> new LclResponse(d.getPackages(), d.getWeightKg(), d.getCubicMeters())).orElse(null);
        return new InternalServiceOrderResponse(o.getId(), o.getInternalOrderNumber(), o.getClient().getId(),
                o.getClient().getBusinessName(),
                o.getClientServiceOrder() == null ? null : o.getClientServiceOrder().getId(), o.getClientOrderNumber(),
                o.getServiceType(), o.getReference(), o.getOrigin().getId(), o.getOrigin().getName(),
                o.getDestination().getId(), o.getDestination().getName(),
                o.getProvider() == null ? null : o.getProvider().getId(),
                o.getProvider() == null ? null : o.getProvider().getBusinessName(), o.getScheduledDate(),
                o.getStatus() == null ? null : o.getStatus().getId(),
                o.getStatus() == null ? null : o.getStatus().getName(),
                o.getBillingStatus(), o.getObservations(), detail, o.getCreatedAt(), o.getUpdatedAt(), o.isActive(),
                o.getVehicle() == null ? null : o.getVehicle().getId(), o.getAssignedVehiclePlateSnapshot(),
                o.getAssignedVehicleTypeSnapshot(), o.getAssignedTrailerPlateSnapshot(),
                o.getAssignedDriver() == null ? null : o.getAssignedDriver().getId(),
                o.getAssignedDriverUsernameSnapshot(), o.getAssignedDriverNameSnapshot(),
                o.getClientSubclient() == null ? null : o.getClientSubclient().getId(),
                o.getClientSubclient() == null ? null : o.getClientSubclient().getSubclient().getBusinessName(),
                o.getAppliedRateRuleId(), o.getAppliedRateType(), o.getAppliedRateBillingUnit(),
                o.getAppliedRatePrice(),
                o.getAppliedRateCurrency(), o.getAppliedRateServiceDate(), o.getAppliedRateMatchLevel(),
                o.getAppliedRateClientName(),
                o.getAppliedRateOriginZoneName(), o.getAppliedRateDestinationZoneName(),
                o.getAppliedRateCargoTypeName(),
                o.getAppliedRateOperationType(), o.getAppliedRateWeightKg(), o.getAppliedRateVolumeM3());
    }

    public record FclResponse(String containerNumber, Long cargoTypeId, String cargoTypeName,
            java.math.BigDecimal cubicMeters, Long emptyWarehouseLocationId, java.time.LocalDate returnDueDate,
            String memo) {
    }

    public record LclResponse(Integer packages, java.math.BigDecimal weightKg, java.math.BigDecimal cubicMeters) {
    }
}
