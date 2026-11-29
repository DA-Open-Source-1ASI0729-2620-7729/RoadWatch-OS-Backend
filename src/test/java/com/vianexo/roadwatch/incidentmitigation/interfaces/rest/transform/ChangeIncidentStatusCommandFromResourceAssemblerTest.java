package com.vianexo.roadwatch.incidentmitigation.interfaces.rest.transform;

import com.vianexo.roadwatch.incidentmitigation.domain.model.valueobjects.IncidentStatus;
import com.vianexo.roadwatch.incidentmitigation.interfaces.rest.resources.ChangeIncidentStatusResource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ChangeIncidentStatusCommandFromResourceAssemblerTest {

    @Test
    void transformsIncidentIdAndResourcePreservingAllCommandValues() {
        var resource = new ChangeIncidentStatusResource(IncidentStatus.IN_PROGRESS, 15L);

        var command = ChangeIncidentStatusCommandFromResourceAssembler.toCommandFromResource(42L, resource);

        assertEquals(42L, command.incidentId());
        assertEquals(IncidentStatus.IN_PROGRESS, command.status());
        assertEquals(15L, command.changedByUserId());
    }

    @Test
    void preservesCommandValidationWhenArgumentsAreInvalid() {
        var validResource = new ChangeIncidentStatusResource(IncidentStatus.RESOLVED, 7L);
        var nullStatusResource = new ChangeIncidentStatusResource(null, 7L);
        var invalidUserResource = new ChangeIncidentStatusResource(IncidentStatus.RESOLVED, 0L);

        assertThrows(IllegalArgumentException.class,
                () -> ChangeIncidentStatusCommandFromResourceAssembler.toCommandFromResource(0L, validResource));
        assertThrows(IllegalArgumentException.class,
                () -> ChangeIncidentStatusCommandFromResourceAssembler.toCommandFromResource(42L, nullStatusResource));
        assertThrows(IllegalArgumentException.class,
                () -> ChangeIncidentStatusCommandFromResourceAssembler.toCommandFromResource(42L, invalidUserResource));
    }
}