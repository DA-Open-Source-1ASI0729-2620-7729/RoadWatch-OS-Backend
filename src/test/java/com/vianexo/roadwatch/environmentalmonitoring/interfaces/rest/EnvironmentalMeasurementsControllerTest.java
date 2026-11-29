package com.vianexo.roadwatch.environmentalmonitoring.interfaces.rest;

import com.vianexo.roadwatch.environmentalmonitoring.domain.model.aggregates.EnvironmentalMeasurement;
import com.vianexo.roadwatch.environmentalmonitoring.domain.model.commands.RegisterEnvironmentalMeasurementCommand;
import com.vianexo.roadwatch.environmentalmonitoring.domain.model.queries.GetAllEnvironmentalMeasurementsQuery;
import com.vianexo.roadwatch.environmentalmonitoring.domain.model.queries.GetEnvironmentalMeasurementsByDateRangeQuery;
import com.vianexo.roadwatch.environmentalmonitoring.domain.model.queries.GetEnvironmentalMeasurementsByMonitoringPointIdQuery;
import com.vianexo.roadwatch.environmentalmonitoring.domain.model.valueobjects.IndicatorType;
import com.vianexo.roadwatch.environmentalmonitoring.domain.model.valueobjects.MeasurementStatus;
import com.vianexo.roadwatch.environmentalmonitoring.domain.services.EnvironmentalMeasurementCommandService;
import com.vianexo.roadwatch.environmentalmonitoring.domain.services.EnvironmentalMeasurementQueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class EnvironmentalMeasurementsControllerTest {

    private EnvironmentalMeasurementCommandService commandService;
    private EnvironmentalMeasurementQueryService queryService;
    private EnvironmentalMeasurementsController controller;

    @BeforeEach
    void setUp() {
        commandService = mock(EnvironmentalMeasurementCommandService.class);
        queryService = mock(EnvironmentalMeasurementQueryService.class);
        controller = new EnvironmentalMeasurementsController(commandService, queryService);
    }

    @Test
    void queriesAllMeasurementsExactlyOnceWhenNoFiltersProvided() {
        var measuredAt = LocalDateTime.of(2026, 10, 5, 10, 0);
        var measurement = measurement(1L, 10L, IndicatorType.AIR, "45.50", measuredAt, MeasurementStatus.COMPLIANT);
        when(queryService.handle(new GetAllEnvironmentalMeasurementsQuery()))
                .thenReturn(List.of(measurement));

        var response = controller.getMeasurements(null, null, null);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().size());
        assertEquals(1L, response.getBody().get(0).id());
        assertEquals(10L, response.getBody().get(0).monitoringPointId());
        assertEquals(IndicatorType.AIR, response.getBody().get(0).indicatorType());
        assertEquals(new BigDecimal("45.50"), response.getBody().get(0).value());
        assertEquals(measuredAt, response.getBody().get(0).measuredAt());
        assertEquals(MeasurementStatus.COMPLIANT, response.getBody().get(0).status());

        verify(queryService, times(1)).handle(new GetAllEnvironmentalMeasurementsQuery());
        verifyNoMoreInteractions(queryService);
        verifyNoInteractions(commandService);
    }

    @Test
    void queriesOnlyByMonitoringPointWithoutCallingGetAll() {
        var measuredAt = LocalDateTime.of(2026, 10, 6, 14, 30);
        var measurement = measurement(2L, 7L, IndicatorType.NOISE, "78.00", measuredAt, MeasurementStatus.WARNING);
        var expectedQuery = new GetEnvironmentalMeasurementsByMonitoringPointIdQuery(7L);
        when(queryService.handle(expectedQuery)).thenReturn(List.of(measurement));

        var response = controller.getMeasurements(7L, null, null);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().size());
        assertEquals(2L, response.getBody().get(0).id());
        assertEquals(7L, response.getBody().get(0).monitoringPointId());

        verify(queryService, times(1)).handle(expectedQuery);
        verify(queryService, never()).handle(any(GetAllEnvironmentalMeasurementsQuery.class));
        verifyNoMoreInteractions(queryService);
        verifyNoInteractions(commandService);
    }

    @Test
    void queriesOnlyByDateRangeWithoutCallingGetAllOrMonitoringPointQuery() {
        var startDate = LocalDate.of(2026, 10, 1);
        var endDate = LocalDate.of(2026, 10, 15);
        var measuredAt = LocalDateTime.of(2026, 10, 10, 9, 15);
        var measurement = measurement(3L, 7L, IndicatorType.WATER, "92.10", measuredAt, MeasurementStatus.NON_COMPLIANT);
        var expectedQuery = new GetEnvironmentalMeasurementsByDateRangeQuery(7L, startDate, endDate);
        when(queryService.handle(expectedQuery)).thenReturn(List.of(measurement));

        var response = controller.getMeasurements(7L, startDate, endDate);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().size());
        assertEquals(3L, response.getBody().get(0).id());
        assertEquals(MeasurementStatus.NON_COMPLIANT, response.getBody().get(0).status());

        verify(queryService, times(1)).handle(expectedQuery);
        verify(queryService, never()).handle(any(GetAllEnvironmentalMeasurementsQuery.class));
        verify(queryService, never()).handle(any(GetEnvironmentalMeasurementsByMonitoringPointIdQuery.class));
        verifyNoMoreInteractions(queryService);
        verifyNoInteractions(commandService);
    }

    @Test
    void returnsBadRequestAndSkipsQueryServiceWhenOnlyStartDateIsProvided() {
        var response = controller.getMeasurements(7L, LocalDate.of(2026, 10, 1), null);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNull(response.getBody());
        verifyNoInteractions(queryService);
        verifyNoInteractions(commandService);
    }

    @Test
    void returnsBadRequestAndSkipsQueryServiceWhenOnlyEndDateIsProvided() {
        var response = controller.getMeasurements(7L, null, LocalDate.of(2026, 10, 15));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNull(response.getBody());
        verifyNoInteractions(queryService);
        verifyNoInteractions(commandService);
    }

    @Test
    void returnsBadRequestAndSkipsQueryServiceWhenDateRangeHasNoMonitoringPointId() {
        var response = controller.getMeasurements(
                null, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 15));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNull(response.getBody());
        verifyNoInteractions(queryService);
        verifyNoInteractions(commandService);
    }

    private EnvironmentalMeasurement measurement(
            Long id,
            Long monitoringPointId,
            IndicatorType indicatorType,
            String value,
            LocalDateTime measuredAt,
            MeasurementStatus status
    ) {
        var entity = new EnvironmentalMeasurement(
                new RegisterEnvironmentalMeasurementCommand(
                        monitoringPointId, indicatorType, new BigDecimal(value), measuredAt),
                status);
        entity.setId(id);
        return entity;
    }
}