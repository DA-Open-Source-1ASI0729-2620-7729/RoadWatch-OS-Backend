package com.vianexo.roadwatch.incidentmitigation.interfaces.rest.transform;

import com.vianexo.roadwatch.incidentmitigation.domain.model.valueobjects.IncidentSeverity;
import com.vianexo.roadwatch.incidentmitigation.interfaces.rest.resources.ChangeIncidentSeverityResource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ChangeIncidentSeverityCommandFromResourceAssemblerTest {

    @Test
    void transformsIncidentIdAndResourcePreservingAllCommandValues() {
        var resource = new ChangeIncidentSeverityResource(IncidentSeverity.CRITICAL);

        var command = ChangeIncidentSeverityCommandFromResourceAssembler.toCommandFromResource(9L, resource);

        assertEquals(9L, command.incidentId());
        assertEquals(IncidentSeverity.CRITICAL, command.severity());
    }

    @Test
    void preservesCommandValidationWhenArgumentsAreInvalid() {
        var validResource = new ChangeIncidentSeverityResource(IncidentSeverity.HIGH);
        var nullSeverityResource = new ChangeIncidentSeverityResource(null);

        assertThrows(IllegalArgumentException.class,
                () -> ChangeIncidentSeverityCommandFromResourceAssembler.toCommandFromResource(-1L, validResource));
        assertThrows(IllegalArgumentException.class,
                () -> ChangeIncidentSeverityCommandFromResourceAssembler.toCommandFromResource(9L, nullSeverityResource));
    }
}