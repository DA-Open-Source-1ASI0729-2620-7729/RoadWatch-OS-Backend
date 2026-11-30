package com.vianexo.roadwatch.incidentmitigation.interfaces.rest.transform;

import com.vianexo.roadwatch.incidentmitigation.domain.model.commands.ChangeIncidentSeverityCommand;
import com.vianexo.roadwatch.incidentmitigation.interfaces.rest.resources.ChangeIncidentSeverityResource;

public final class ChangeIncidentSeverityCommandFromResourceAssembler {

    private ChangeIncidentSeverityCommandFromResourceAssembler() {
    }

    public static ChangeIncidentSeverityCommand toCommandFromResource(Long incidentId,
                                                                      ChangeIncidentSeverityResource resource) {
        return new ChangeIncidentSeverityCommand(incidentId, resource.severity());
    }
}