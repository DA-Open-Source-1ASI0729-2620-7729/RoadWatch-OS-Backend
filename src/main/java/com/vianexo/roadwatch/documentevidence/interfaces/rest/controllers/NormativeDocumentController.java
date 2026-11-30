package com.vianexo.roadwatch.documentevidence.interfaces.rest.controllers;

import com.vianexo.roadwatch.documentevidence.application.services.FileStorageService;
import com.vianexo.roadwatch.documentevidence.application.services.NormativeDocumentService;
import com.vianexo.roadwatch.documentevidence.domain.model.entities.DocumentVersion;
import com.vianexo.roadwatch.documentevidence.interfaces.rest.resources.CreateNormativeDocumentResource;
import com.vianexo.roadwatch.documentevidence.interfaces.rest.resources.NormativeDocumentResource;
import com.vianexo.roadwatch.documentevidence.interfaces.rest.resources.NormativeDocumentVersionResource;
import com.vianexo.roadwatch.documentevidence.interfaces.rest.transform.NormativeDocumentResourceFromEntityAssembler;
import com.vianexo.roadwatch.documentevidence.interfaces.rest.transform.NormativeDocumentVersionResourceFromEntityAssembler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api/v1/normative-documents")
@CrossOrigin(
        origins = "${app.cors.allowed-origins:http://localhost:4200}",
        exposedHeaders = HttpHeaders.CONTENT_DISPOSITION)
@Tag(name = "Normative Documents", description = "Normative Document Management Endpoints")
public class NormativeDocumentController {

    private final NormativeDocumentService documentService;
    private final FileStorageService fileStorageService;

    public NormativeDocumentController(NormativeDocumentService documentService,
                                       FileStorageService fileStorageService) {
        this.documentService = documentService;
        this.fileStorageService = fileStorageService;
    }

    @Operation(
            summary = "Get all normative documents",
            description = "Retrieves all registered normative documents"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Normative documents retrieved")
    })
    @GetMapping
    public ResponseEntity<List<NormativeDocumentResource>> getDocuments() {
        var resources = documentService.findAll().stream()
                .map(this::toDocumentResource)
                .toList();
        return ResponseEntity.ok(resources);
    }

    @Operation(
            summary = "Get normative document by identifier",
            description = "Retrieves a normative document by its ID"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Normative document found"),
            @ApiResponse(responseCode = "404", description = "Normative document not found", content = @Content)
    })
    @GetMapping("/{documentId}")
    public ResponseEntity<NormativeDocumentResource> getDocumentById(@PathVariable Long documentId) {
        return documentService.findById(documentId)
                .map(this::toDocumentResource)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(
            summary = "Create normative document",
            description = "Registers a new normative document associated with a project"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Normative document created"),
            @ApiResponse(responseCode = "400", description = "Invalid normative document data",
                        content = @Content(mediaType = "application/problem+json",
                                schema = @Schema(implementation = ProblemDetail.class)))
    })
    @PostMapping
    public ResponseEntity<NormativeDocumentResource> createDocument(
            @Valid @RequestBody CreateNormativeDocumentResource resource) {
        var document = documentService.createDocument(resource.projectId(), resource.name());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(toDocumentResource(document));
    }

    @Operation(
            summary = "Upload the file of a normative document",
            description = "Uploads a new file version for an existing normative document"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Normative document version uploaded"),
            @ApiResponse(responseCode = "400", description = "Empty file", content = @Content),
            @ApiResponse(responseCode = "404", description = "Normative document not found", content = @Content)
    })
    @PostMapping(value = "/{documentId}/file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<NormativeDocumentResource> uploadDocumentFile(
            @PathVariable Long documentId,
            @RequestParam("file") MultipartFile file,
            @RequestParam("uploadedByUserId") Long uploadedByUserId) {
        if (documentService.findById(documentId).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        var fileName = Objects.requireNonNullElse(file.getOriginalFilename(), "file");
        var storedFileName = fileStorageService.store(file);
        return documentService.uploadNewVersion(documentId, fileName, storedFileName, uploadedByUserId)
                .map(this::toDocumentResource)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(
            summary = "Get normative document version history",
            description = "Retrieves the uploaded versions of a normative document"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Document versions retrieved"),
            @ApiResponse(responseCode = "404", description = "Normative document not found", content = @Content)
    })
    @GetMapping("/{documentId}/versions")
    public ResponseEntity<List<NormativeDocumentVersionResource>> getDocumentVersions(@PathVariable Long documentId) {
        if (documentService.findById(documentId).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        var versions = documentService.findVersions(documentId).stream()
                .sorted(Comparator.comparingInt(DocumentVersion::getVersionNumber).reversed())
                .map(NormativeDocumentVersionResourceFromEntityAssembler::toResourceFrom)
                .toList();
        return ResponseEntity.ok(versions);
    }

    @Operation(
            summary = "Download the current file of a normative document",
            description = "Downloads the latest uploaded binary file for a normative document"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Normative document file downloaded",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE,
                            schema = @Schema(type = "string", format = "binary")
                    )
            ),
            @ApiResponse(responseCode = "404", description = "Normative document version or stored file not found", content = @Content)
    })
    @GetMapping("/{documentId}/file")
    public ResponseEntity<Resource> downloadDocumentFile(@PathVariable Long documentId) {
        var version = documentService.findCurrentVersion(documentId);
        if (version.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        var file = fileStorageService.load(version.get().getStoredFileName());
        if (file.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        var contentDisposition = ContentDisposition.attachment()
                .filename(version.get().getFileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition.toString())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(file.get());
    }

    private NormativeDocumentResource toDocumentResource(
            com.vianexo.roadwatch.documentevidence.domain.model.aggregates.NormativeDocument document) {
        var currentVersion = documentService.findCurrentVersion(document.getId()).orElse(null);
        return NormativeDocumentResourceFromEntityAssembler.toResourceFrom(document, currentVersion);
    }
}
