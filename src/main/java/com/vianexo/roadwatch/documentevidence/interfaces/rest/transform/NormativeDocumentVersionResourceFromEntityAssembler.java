package com.vianexo.roadwatch.documentevidence.interfaces.rest.transform;

import com.vianexo.roadwatch.documentevidence.domain.model.entities.DocumentVersion;
import com.vianexo.roadwatch.documentevidence.interfaces.rest.resources.NormativeDocumentVersionResource;

public final class NormativeDocumentVersionResourceFromEntityAssembler {

    private NormativeDocumentVersionResourceFromEntityAssembler() {
    }

    public static NormativeDocumentVersionResource toResourceFrom(DocumentVersion version) {
        return new NormativeDocumentVersionResource(
                version.getId(),
                version.getVersionNumber(),
                version.getFileName(),
                version.getUploadedByUserId(),
                version.getCreatedAt().toInstant()
        );
    }
}
