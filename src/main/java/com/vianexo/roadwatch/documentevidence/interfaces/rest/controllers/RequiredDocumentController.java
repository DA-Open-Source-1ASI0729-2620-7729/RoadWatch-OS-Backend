package com.vianexo.roadwatch.documentevidence.interfaces.rest.controllers;

import com.vianexo.roadwatch.documentevidence.application.services.RequiredDocumentService;
import com.vianexo.roadwatch.documentevidence.interfaces.rest.resources.CreateRequiredDocumentResource;
import com.vianexo.roadwatch.documentevidence.interfaces.rest.resources.RequiredDocumentResource;
import com.vianexo.roadwatch.documentevidence.interfaces.rest.transform.RequiredDocumentResourceFromEntityAssembler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/required-documents")
@CrossOrigin(origins = "${app.cors.allowed-origins:http://localhost:4200}")
@Tag(name = "Required Documents", description = "Required Document Management Endpoints")
public class RequiredDocumentController {

    private final RequiredDocumentService requiredDocumentService;

    public RequiredDocumentController(RequiredDocumentService requiredDocumentService) {
        this.requiredDocumentService = requiredDocumentService;
    }

    @Operation(
            summary = "Get all required documents",
            description = "Retrieves all required document definitions across project milestones"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Required documents retrieved")
    })
    @GetMapping
    public ResponseEntity<List<RequiredDocumentResource>> getRequiredDocuments() {
        var resources = requiredDocumentService.findAll().stream()
                .map(RequiredDocumentResourceFromEntityAssembler::toResourceFrom)
                .toList();
        return ResponseEntity.ok(resources);
    }

    @Operation(
            summary = "Create required document",
            description = "Defines a required document deliverable for a project milestone"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Required document created"),
            @ApiResponse(responseCode = "400", description = "Invalid required document data",
                        content = @Content(mediaType = "application/problem+json",
                                schema = @Schema(implementation = ProblemDetail.class)))
    })
    @PostMapping
    public ResponseEntity<RequiredDocumentResource> createRequiredDocument(
            @Valid @RequestBody CreateRequiredDocumentResource resource) {
        var document = requiredDocumentService.defineRequirement(
                resource.projectId(),
                resource.milestoneName(),
                resource.documentName(),
                resource.mandatory(),
                resource.dueDate());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(RequiredDocumentResourceFromEntityAssembler.toResourceFrom(document));
    }
}
