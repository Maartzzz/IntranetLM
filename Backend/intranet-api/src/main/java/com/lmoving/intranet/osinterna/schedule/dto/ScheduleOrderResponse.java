package com.lmoving.intranet.osinterna.schedule.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ScheduleOrderResponse(
    Long id,
    Long internalOrderNumber,
    Long clientId,
    String clientName,
    Long clientServiceOrderId,
    String clientOrderNumber,
    String serviceType,
    String reference,
    Long originLocationId,
    String originName,
    Long destinationLocationId,
    String destinationName,
    Long providerId,
    String providerName,
    LocalDate scheduledDate,
    Long statusId,
    String statusName,
    String billingStatus,
    String observations,
    ScheduleFclDetailResponse fclDetail,
    ScheduleLclDetailResponse lclDetail,
    Long vehicleId, String assignedVehiclePlate, String assignedVehicleType, String assignedTrailerPlate,
    Long assignedDriverId, String assignedDriverUsername, String assignedDriverName,
    Long clientSubclientId, String subclientName,
    BigDecimal appliedRatePrice, String appliedRateCurrency, String appliedRateBillingUnit
) {}
