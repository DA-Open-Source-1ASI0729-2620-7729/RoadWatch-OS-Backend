package com.vianexo.roadwatch.documentevidence.interfaces.rest.resources;

import java.time.Instant;

public record NormativeDocumentVersionResource(
        Long id,
        Integer versionNumber,
        String fileName,
        Long uploadedByUserId,
        Instant uploadedAt) {
}
