package com.vianexo.roadwatch.incidentmitigation.interfaces.rest.transform;

import com.vianexo.roadwatch.incidentmitigation.domain.model.commands.ChangeIncidentStatusCommand;
import com.vianexo.roadwatch.incidentmitigation.interfaces.rest.resources.ChangeIncidentStatusResource;

public final class ChangeIncidentStatusCommandFromResourceAssembler {

    private ChangeIncidentStatusCommandFromResourceAssembler() {
    }

    public static ChangeIncidentStatusCommand toCommandFromResource(Long incidentId,
                                                                    ChangeIncidentStatusResource resource) {
        return new ChangeIncidentStatusCommand(incidentId, resource.status(), resource.changedByUserId());
    }
}
