package com.vianexo.roadwatch.environmentalmonitoring.application.internal.commandservices;

import com.vianexo.roadwatch.environmentalmonitoring.domain.model.aggregates.EnvironmentalAlert;
import com.vianexo.roadwatch.environmentalmonitoring.domain.model.aggregates.EnvironmentalMeasurement;
import com.vianexo.roadwatch.environmentalmonitoring.domain.model.aggregates.NormativeThreshold;
import com.vianexo.roadwatch.environmentalmonitoring.domain.model.commands.RegisterEnvironmentalMeasurementCommand;
import com.vianexo.roadwatch.environmentalmonitoring.domain.model.commands.UpsertNormativeThresholdCommand;
import com.vianexo.roadwatch.environmentalmonitoring.domain.model.valueobjects.IndicatorType;
import com.vianexo.roadwatch.environmentalmonitoring.domain.model.valueobjects.MeasurementStatus;
import com.vianexo.roadwatch.environmentalmonitoring.domain.repositories.EnvironmentalAlertRepository;
import com.vianexo.roadwatch.environmentalmonitoring.domain.repositories.EnvironmentalMeasurementRepository;
import com.vianexo.roadwatch.environmentalmonitoring.domain.repositories.NormativeThresholdRepository;
import com.vianexo.roadwatch.incidentmitigation.application.events.EnvironmentalAlertGeneratedEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class EnvironmentalMeasurementCommandServiceImplTest {

    private static final LocalDateTime MEASURED_AT = LocalDateTime.of(2026, 11, 15, 9, 30, 0);
    private static final String EXPECTED_ALERT_MESSAGE = "Environmental threshold exceeded";

    private EnvironmentalMeasurementRepository measurementRepository;
    private NormativeThresholdRepository thresholdRepository;
    private EnvironmentalAlertRepository alertRepository;
    private ApplicationEventPublisher eventPublisher;
    private EnvironmentalMeasurementCommandServiceImpl service;

    @BeforeEach
    void setUp() {
        measurementRepository = mock(EnvironmentalMeasurementRepository.class);
        thresholdRepository = mock(NormativeThresholdRepository.class);
        alertRepository = mock(EnvironmentalAlertRepository.class);
        eventPublisher = mock(ApplicationEventPublisher.class);
        service = new EnvironmentalMeasurementCommandServiceImpl(
                measurementRepository, thresholdRepository, alertRepository, eventPublisher);
    }

    @Test
    void registersCompliantMeasurementWithoutAlertOrEventWhenNoThresholdExists() {
        var command = new RegisterEnvironmentalMeasurementCommand(
                12L, IndicatorType.WATER, new BigDecimal("42.50"), MEASURED_AT);
        when(thresholdRepository.findByIndicatorType(IndicatorType.WATER)).thenReturn(Optional.empty());
        stubSavedMeasurementWithId(100L);

        var result = service.handle(command);

        assertEquals(100L, result.getId());
        assertEquals(12L, result.getMonitoringPointId());
        assertEquals(IndicatorType.WATER, result.getIndicatorType());
        assertEquals(new BigDecimal("42.50"), result.getValue());
        assertEquals(MEASURED_AT, result.getMeasuredAt());
        assertEquals(MeasurementStatus.COMPLIANT, result.getStatus());

        verify(thresholdRepository, times(1)).findByIndicatorType(IndicatorType.WATER);
        verify(measurementRepository, times(1)).save(any(EnvironmentalMeasurement.class));
        verifyNoMoreInteractions(thresholdRepository, measurementRepository);
        verifyNoInteractions(alertRepository, eventPublisher);
    }

    @Test
    void registersCompliantMeasurementWithoutAlertOrEventWhenValueIsBelowWarningLimit() {
        var threshold = threshold(IndicatorType.AIR, "ug/m3", "50.00", "100.00");
        var command = new RegisterEnvironmentalMeasurementCommand(
                5L, IndicatorType.AIR, new BigDecimal("49.99"), MEASURED_AT);
        when(thresholdRepository.findByIndicatorType(IndicatorType.AIR)).thenReturn(Optional.of(threshold));
        stubSavedMeasurementWithId(101L);

        var result = service.handle(command);

        assertEquals(101L, result.getId());
        assertEquals(5L, result.getMonitoringPointId());
        assertEquals(IndicatorType.AIR, result.getIndicatorType());
        assertEquals(new BigDecimal("49.99"), result.getValue());
        assertEquals(MEASURED_AT, result.getMeasuredAt());
        assertEquals(MeasurementStatus.COMPLIANT, result.getStatus());

        verify(thresholdRepository, times(1)).findByIndicatorType(IndicatorType.AIR);
        verify(measurementRepository, times(1)).save(any(EnvironmentalMeasurement.class));
        verifyNoMoreInteractions(thresholdRepository, measurementRepository);
        verifyNoInteractions(alertRepository, eventPublisher);
    }

    @Test
    void registersWarningMeasurementAndPersistsAlertWithoutEventWhenValueEqualsWarningLimit() {
        var threshold = threshold(IndicatorType.NOISE, "dB", "70.00", "85.00");
        var command = new RegisterEnvironmentalMeasurementCommand(
                7L, IndicatorType.NOISE, new BigDecimal("70.00"), MEASURED_AT);
        when(thresholdRepository.findByIndicatorType(IndicatorType.NOISE)).thenReturn(Optional.of(threshold));
        stubSavedMeasurementWithId(102L);

        var result = service.handle(command);

        assertEquals(102L, result.getId());
        assertEquals(7L, result.getMonitoringPointId());
        assertEquals(IndicatorType.NOISE, result.getIndicatorType());
        assertEquals(new BigDecimal("70.00"), result.getValue());
        assertEquals(MEASURED_AT, result.getMeasuredAt());
        assertEquals(MeasurementStatus.WARNING, result.getStatus());

        var alertCaptor = ArgumentCaptor.forClass(EnvironmentalAlert.class);
        verify(alertRepository, times(1)).save(alertCaptor.capture());
        var savedAlert = alertCaptor.getValue();
        assertEquals(102L, savedAlert.getMeasurementId());
        assertEquals(EXPECTED_ALERT_MESSAGE, savedAlert.getMessage());
        assertFalse(savedAlert.isAcknowledged());

        verify(thresholdRepository, times(1)).findByIndicatorType(IndicatorType.NOISE);
        verify(measurementRepository, times(1)).save(any(EnvironmentalMeasurement.class));
        verifyNoMoreInteractions(thresholdRepository, measurementRepository, alertRepository);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void registersWarningMeasurementAndPersistsAlertWithoutEventWhenValueIsBetweenLimits() {
        var threshold = threshold(IndicatorType.NOISE, "dB", "70.00", "85.00");
        var command = new RegisterEnvironmentalMeasurementCommand(
                8L, IndicatorType.NOISE, new BigDecimal("77.50"), MEASURED_AT);
        when(thresholdRepository.findByIndicatorType(IndicatorType.NOISE)).thenReturn(Optional.of(threshold));
        stubSavedMeasurementWithId(103L);

        var result = service.handle(command);

        assertEquals(103L, result.getId());
        assertEquals(8L, result.getMonitoringPointId());
        assertEquals(IndicatorType.NOISE, result.getIndicatorType());
        assertEquals(new BigDecimal("77.50"), result.getValue());
        assertEquals(MEASURED_AT, result.getMeasuredAt());
        assertEquals(MeasurementStatus.WARNING, result.getStatus());

        var alertCaptor = ArgumentCaptor.forClass(EnvironmentalAlert.class);
        verify(alertRepository, times(1)).save(alertCaptor.capture());
        var savedAlert = alertCaptor.getValue();
        assertEquals(103L, savedAlert.getMeasurementId());
        assertEquals(EXPECTED_ALERT_MESSAGE, savedAlert.getMessage());
        assertFalse(savedAlert.isAcknowledged());

        verify(thresholdRepository, times(1)).findByIndicatorType(IndicatorType.NOISE);
        verify(measurementRepository, times(1)).save(any(EnvironmentalMeasurement.class));
        verifyNoMoreInteractions(thresholdRepository, measurementRepository, alertRepository);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void registersNonCompliantMeasurementWithAlertAndEventWhenValueEqualsMaximumLimit() {
        var threshold = threshold(IndicatorType.NOISE, "dB", "70.00", "85.00");
        var command = new RegisterEnvironmentalMeasurementCommand(
                9L, IndicatorType.NOISE, new BigDecimal("85.00"), MEASURED_AT);
        when(thresholdRepository.findByIndicatorType(IndicatorType.NOISE)).thenReturn(Optional.of(threshold));
        stubSavedMeasurementWithId(104L);

        var result = service.handle(command);

        assertEquals(104L, result.getId());
        assertEquals(9L, result.getMonitoringPointId());
        assertEquals(IndicatorType.NOISE, result.getIndicatorType());
        assertEquals(new BigDecimal("85.00"), result.getValue());
        assertEquals(MEASURED_AT, result.getMeasuredAt());
        assertEquals(MeasurementStatus.NON_COMPLIANT, result.getStatus());

        var alertCaptor = ArgumentCaptor.forClass(EnvironmentalAlert.class);
        verify(alertRepository, times(1)).save(alertCaptor.capture());
        var savedAlert = alertCaptor.getValue();
        assertEquals(104L, savedAlert.getMeasurementId());
        assertEquals(EXPECTED_ALERT_MESSAGE, savedAlert.getMessage());
        assertFalse(savedAlert.isAcknowledged());

        var eventCaptor = ArgumentCaptor.forClass(EnvironmentalAlertGeneratedEvent.class);
        verify(eventPublisher, times(1)).publishEvent(eventCaptor.capture());
        var event = eventCaptor.getValue();
        assertEquals(104L, event.measurementId());
        assertEquals(EXPECTED_ALERT_MESSAGE, event.title());
        assertEquals(EXPECTED_ALERT_MESSAGE, event.description());
        assertEquals("HIGH", event.severity());

        verify(thresholdRepository, times(1)).findByIndicatorType(IndicatorType.NOISE);
        verify(measurementRepository, times(1)).save(any(EnvironmentalMeasurement.class));
        verifyNoMoreInteractions(thresholdRepository, measurementRepository, alertRepository, eventPublisher);
    }

    @Test
    void registersNonCompliantMeasurementPersistsAlertAndPublishesEventWhenValueExceedsMaximumLimit() {
        var threshold = threshold(IndicatorType.AIR, "ug/m3", "50.00", "100.00");
        var command = new RegisterEnvironmentalMeasurementCommand(
                15L, IndicatorType.AIR, new BigDecimal("125.75"), MEASURED_AT);
        when(thresholdRepository.findByIndicatorType(IndicatorType.AIR)).thenReturn(Optional.of(threshold));
        stubSavedMeasurementWithId(105L);

        var result = service.handle(command);

        assertEquals(105L, result.getId());
        assertEquals(15L, result.getMonitoringPointId());
        assertEquals(IndicatorType.AIR, result.getIndicatorType());
        assertEquals(new BigDecimal("125.75"), result.getValue());
        assertEquals(MEASURED_AT, result.getMeasuredAt());
        assertEquals(MeasurementStatus.NON_COMPLIANT, result.getStatus());

        var alertCaptor = ArgumentCaptor.forClass(EnvironmentalAlert.class);
        verify(alertRepository, times(1)).save(alertCaptor.capture());
        var savedAlert = alertCaptor.getValue();
        assertEquals(105L, savedAlert.getMeasurementId());
        assertEquals(EXPECTED_ALERT_MESSAGE, savedAlert.getMessage());
        assertFalse(savedAlert.isAcknowledged());

        var eventCaptor = ArgumentCaptor.forClass(EnvironmentalAlertGeneratedEvent.class);
        verify(eventPublisher, times(1)).publishEvent(eventCaptor.capture());
        var event = eventCaptor.getValue();
        assertEquals(105L, event.measurementId());
        assertEquals(EXPECTED_ALERT_MESSAGE, event.title());
        assertEquals(EXPECTED_ALERT_MESSAGE, event.description());
        assertEquals("HIGH", event.severity());

        verify(thresholdRepository, times(1)).findByIndicatorType(IndicatorType.AIR);
        verify(measurementRepository, times(1)).save(any(EnvironmentalMeasurement.class));
        verifyNoMoreInteractions(thresholdRepository, measurementRepository, alertRepository, eventPublisher);
    }

    @Test
    void propagatesRepositoryFailureWithoutPersistingAlertOrPublishingEvent() {
        var threshold = threshold(IndicatorType.WATER, "NTU", "30.00", "60.00");
        var command = new RegisterEnvironmentalMeasurementCommand(
                20L, IndicatorType.WATER, new BigDecimal("75.00"), MEASURED_AT);
        var persistenceFailure = new RuntimeException("Database write failed");
        when(thresholdRepository.findByIndicatorType(IndicatorType.WATER)).thenReturn(Optional.of(threshold));
        when(measurementRepository.save(any(EnvironmentalMeasurement.class))).thenThrow(persistenceFailure);

        var thrown = assertThrows(RuntimeException.class, () -> service.handle(command));

        assertSame(persistenceFailure, thrown);
        verify(thresholdRepository, times(1)).findByIndicatorType(IndicatorType.WATER);
        verify(measurementRepository, times(1)).save(any(EnvironmentalMeasurement.class));
        verifyNoMoreInteractions(thresholdRepository, measurementRepository);
        verifyNoInteractions(alertRepository, eventPublisher);
    }

    private NormativeThreshold threshold(
            IndicatorType indicatorType,
            String unit,
            String warningLimit,
            String maximumLimit
    ) {
        return new NormativeThreshold(new UpsertNormativeThresholdCommand(
                indicatorType, unit, new BigDecimal(warningLimit), new BigDecimal(maximumLimit)));
    }

    private void stubSavedMeasurementWithId(Long id) {
        when(measurementRepository.save(any(EnvironmentalMeasurement.class))).thenAnswer(invocation -> {
            var measurement = invocation.getArgument(0, EnvironmentalMeasurement.class);
            measurement.setId(id);
            return measurement;
        });
    }
}
