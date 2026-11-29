package com.vianexo.roadwatch.incidentmitigation.interfaces.rest;

import com.vianexo.roadwatch.incidentmitigation.domain.model.aggregates.EnvironmentalIncident;
import com.vianexo.roadwatch.incidentmitigation.domain.model.commands.ChangeIncidentSeverityCommand;
import com.vianexo.roadwatch.incidentmitigation.domain.model.commands.ChangeIncidentStatusCommand;
import com.vianexo.roadwatch.incidentmitigation.domain.model.valueobjects.IncidentSeverity;
import com.vianexo.roadwatch.incidentmitigation.domain.model.valueobjects.IncidentStatus;
import com.vianexo.roadwatch.incidentmitigation.domain.services.EnvironmentalIncidentCommandService;
import com.vianexo.roadwatch.incidentmitigation.domain.services.EnvironmentalIncidentQueryService;
import com.vianexo.roadwatch.incidentmitigation.interfaces.rest.resources.ChangeIncidentSeverityResource;
import com.vianexo.roadwatch.incidentmitigation.interfaces.rest.resources.ChangeIncidentStatusResource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class EnvironmentalIncidentsControllerTest {

    private EnvironmentalIncidentCommandService commandService;
    private EnvironmentalIncidentQueryService queryService;
    private EnvironmentalIncidentsController controller;

    @BeforeEach
    void setUp() {
        commandService = mock(EnvironmentalIncidentCommandService.class);
        queryService = mock(EnvironmentalIncidentQueryService.class);
        controller = new EnvironmentalIncidentsController(commandService, queryService);
    }

    @Test
    void changeStatusDelegatesCommandCreationAndReturnsMappedResource() {
        var timestamp = LocalDateTime.of(2026, 11, 20, 10, 15);
        var expectedCommand = new ChangeIncidentStatusCommand(5L, IncidentStatus.IN_PROGRESS, 12L);
        var updatedIncident = EnvironmentalIncident.reconstitute(
                5L, 100L, "Noise exceedance", "Above 85 dB",
                IncidentStatus.IN_PROGRESS, IncidentSeverity.HIGH, timestamp, timestamp);
        when(commandService.handle(expectedCommand)).thenReturn(updatedIncident);

        var response = controller.changeStatus(5L, new ChangeIncidentStatusResource(IncidentStatus.IN_PROGRESS, 12L));

        assertEquals(5L, response.id());
        assertEquals(100L, response.measurementId());
        assertEquals("Noise exceedance", response.title());
        assertEquals("Above 85 dB", response.description());
        assertEquals(IncidentStatus.IN_PROGRESS, response.status());
        assertEquals(IncidentSeverity.HIGH, response.severity());
        assertEquals(timestamp, response.createdAt());
        assertEquals(timestamp, response.updatedAt());

        verify(commandService, times(1)).handle(expectedCommand);
        verifyNoMoreInteractions(commandService);
        verifyNoInteractions(queryService);
    }

    @Test
    void changeSeverityDelegatesCommandCreationAndReturnsMappedResource() {
        var timestamp = LocalDateTime.of(2026, 11, 20, 11, 0);
        var expectedCommand = new ChangeIncidentSeverityCommand(8L, IncidentSeverity.CRITICAL);
        var updatedIncident = EnvironmentalIncident.reconstitute(
                8L, 200L, "Water turbidity", "High NTU value",
                IncidentStatus.OPEN, IncidentSeverity.CRITICAL, timestamp, timestamp);
        when(commandService.handle(expectedCommand)).thenReturn(updatedIncident);

        var response = controller.changeSeverity(8L, new ChangeIncidentSeverityResource(IncidentSeverity.CRITICAL));

        assertEquals(8L, response.id());
        assertEquals(200L, response.measurementId());
        assertEquals(IncidentStatus.OPEN, response.status());
        assertEquals(IncidentSeverity.CRITICAL, response.severity());

        verify(commandService, times(1)).handle(expectedCommand);
        verifyNoMoreInteractions(commandService);
        verifyNoInteractions(queryService);
    }
}