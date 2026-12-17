package fr.cabinetmedical.api.controller;

import fr.cabinetmedical.api.dto.DocumentDto;
import fr.cabinetmedical.api.service.DocumentService;
import fr.cabinetmedical.api.service.DocumentTelechargement;
import fr.cabinetmedical.api.service.FichierEntrant;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Documents (fichiers) joints à une consultation.
 * <p>Données médicales : réservé au rôle {@code MEDECIN} (et donc {@code ADMIN} par hiérarchie).</p>
 */
@RestController
@RequestMapping("/api/consultations/{numero}/documents")
@PreAuthorize("hasRole('MEDECIN')")
@Tag(name = "Documents", description = "Documents joints à une consultation (personnel médical)")
public class DocumentController {

    private final DocumentService documentService;

    /**
     * Crée le contrôleur.
     *
     * @param documentService service des documents
     */
    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    /**
     * Joint un fichier à une consultation.
     *
     * @param numero  numéro de la consultation
     * @param fichier fichier envoyé en {@code multipart/form-data} (partie « fichier »)
     * @return les métadonnées du document créé, avec l'en-tête {@code Location}
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Joindre un document à une consultation",
            description = "Envoi en multipart/form-data (partie `fichier`). Types acceptés : PDF, PNG, JPEG, "
                    + "texte ; taille maximale : 5 Mo.")
    @ApiResponse(responseCode = "201", description = "Document joint")
    @ApiResponse(responseCode = "400", description = "Fichier absent, vide ou sans nom",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Réservé au personnel médical",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Consultation introuvable",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "413", description = "Fichier trop volumineux",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "415", description = "Type de fichier non autorisé",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<DocumentDto> joindre(
            @Parameter(description = "Numéro de la consultation") @PathVariable Long numero,
            @Parameter(description = "Fichier à joindre") @RequestPart("fichier") MultipartFile fichier) {
        DocumentDto document = documentService.joindre(numero, new FichierEntrant(
                fichier.getOriginalFilename(), fichier.getContentType(), fichier.getSize(), fichier));
        URI emplacement = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{idDocument}")
                .buildAndExpand(document.id())
                .toUri();
        return ResponseEntity.created(emplacement).body(document);
    }

    /**
     * Liste les documents joints à une consultation.
     *
     * @param numero numéro de la consultation
     * @return les métadonnées des documents
     */
    @GetMapping
    @Operation(summary = "Lister les documents d'une consultation")
    @ApiResponse(responseCode = "200", description = "Documents joints (liste éventuellement vide)")
    @ApiResponse(responseCode = "404", description = "Consultation introuvable",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public List<DocumentDto> lister(@Parameter(description = "Numéro de la consultation") @PathVariable Long numero) {
        return documentService.lister(numero);
    }

    /**
     * Télécharge un document joint.
     *
     * @param numero     numéro de la consultation
     * @param idDocument identifiant du document
     * @return le contenu du document, en pièce jointe
     */
    @GetMapping("/{idDocument}")
    @Operation(summary = "Télécharger un document")
    @ApiResponse(responseCode = "200", description = "Contenu du document",
            content = @Content(mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE,
                    schema = @Schema(type = "string", format = "binary")))
    @ApiResponse(responseCode = "404", description = "Document introuvable pour cette consultation",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Resource> telecharger(
            @Parameter(description = "Numéro de la consultation") @PathVariable Long numero,
            @Parameter(description = "Identifiant du document") @PathVariable Long idDocument) {
        DocumentTelechargement document = documentService.telecharger(numero, idDocument);
        ContentDisposition piecejointe = ContentDisposition.attachment()
                .filename(document.nomFichier(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(document.typeContenu()))
                .contentLength(document.taille())
                .header(HttpHeaders.CONTENT_DISPOSITION, piecejointe.toString())
                .body(document.contenu());
    }

    /**
     * Supprime un document joint.
     *
     * @param numero     numéro de la consultation
     * @param idDocument identifiant du document
     */
    @DeleteMapping("/{idDocument}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un document")
    @ApiResponse(responseCode = "204", description = "Document supprimé")
    @ApiResponse(responseCode = "404", description = "Document introuvable pour cette consultation",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public void supprimer(@Parameter(description = "Numéro de la consultation") @PathVariable Long numero,
                          @Parameter(description = "Identifiant du document") @PathVariable Long idDocument) {
        documentService.supprimer(numero, idDocument);
    }
}
