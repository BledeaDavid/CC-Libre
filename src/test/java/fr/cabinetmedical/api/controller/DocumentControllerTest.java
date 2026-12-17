package fr.cabinetmedical.api.controller;

import fr.cabinetmedical.api.dto.DocumentDto;
import fr.cabinetmedical.api.entity.Role;
import fr.cabinetmedical.api.exception.TypeFichierNonSupporteException;
import fr.cabinetmedical.api.service.DocumentTelechargement;
import fr.cabinetmedical.api.service.FichierEntrant;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests web des documents joints : envoi multipart, téléchargement, droits d'accès et erreurs.
 */
class DocumentControllerTest extends ControleurTestSupport {

    private static final byte[] PDF = "%PDF-1.7".getBytes(StandardCharsets.US_ASCII);

    @Test
    void joindreUnDocumentRetourne201EtSonEmplacement() throws Exception {
        when(documentService.joindre(eq(42L), any())).thenReturn(new DocumentDto(
                7L, "compte-rendu.pdf", "application/pdf", PDF.length, LocalDateTime.of(2026, 12, 14, 10, 0)));

        mockMvc.perform(multipart("/api/consultations/42/documents")
                        .file(new MockMultipartFile("fichier", "compte-rendu.pdf", "application/pdf", PDF))
                        .with(connecte(Role.MEDECIN)))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, "http://localhost/api/consultations/42/documents/7"))
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.nomFichier").value("compte-rendu.pdf"));

        ArgumentCaptor<FichierEntrant> fichier = ArgumentCaptor.forClass(FichierEntrant.class);
        verify(documentService).joindre(eq(42L), fichier.capture());
        assertThat(fichier.getValue().nomOriginal()).isEqualTo("compte-rendu.pdf");
        assertThat(fichier.getValue().typeContenu()).isEqualTo("application/pdf");
        assertThat(fichier.getValue().taille()).isEqualTo(PDF.length);
        assertThat(fichier.getValue().contenu().getInputStream()).hasBinaryContent(PDF);
    }

    @Test
    void sansFichierLaRequeteEstRefuseeAvecUnMessageFrancais() throws Exception {
        mockMvc.perform(multipart("/api/consultations/42/documents").with(connecte(Role.MEDECIN)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Requête invalide"))
                .andExpect(jsonPath("$.detail")
                        .value("La partie obligatoire « fichier » est absente de la requête multipart."))
                .andExpect(jsonPath("$.horodatage").exists());
        verifyNoInteractions(documentService);
    }

    @Test
    void unTypeDeFichierRefuseRetourne415() throws Exception {
        when(documentService.joindre(eq(42L), any())).thenThrow(
                new TypeFichierNonSupporteException("Type de fichier non autorisé : application/x-msdownload"));

        mockMvc.perform(multipart("/api/consultations/42/documents")
                        .file(new MockMultipartFile("fichier", "outil.exe", "application/x-msdownload", PDF))
                        .with(connecte(Role.MEDECIN)))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.title").value("Type de fichier non supporté"));
    }

    @Test
    void unFichierTropVolumineuxRetourne413EnFrancais() throws Exception {
        when(documentService.joindre(eq(42L), any())).thenThrow(new MaxUploadSizeExceededException(5_242_880L));

        mockMvc.perform(multipart("/api/consultations/42/documents")
                        .file(new MockMultipartFile("fichier", "scanner.pdf", "application/pdf", PDF))
                        .with(connecte(Role.MEDECIN)))
                .andExpect(status().is(413))
                .andExpect(jsonPath("$.title").value("Contenu trop volumineux"))
                .andExpect(jsonPath("$.detail").value("Le fichier dépasse la taille maximale autorisée."));
    }

    @Test
    void listerLesDocumentsDUneConsultation() throws Exception {
        when(documentService.lister(42L)).thenReturn(List.of(new DocumentDto(
                7L, "compte-rendu.pdf", "application/pdf", PDF.length, LocalDateTime.of(2026, 12, 14, 10, 0))));

        mockMvc.perform(get("/api/consultations/42/documents").with(connecte(Role.MEDECIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].dateAjout").value("2026-12-14T10:00:00"));
    }

    @Test
    void telechargerUnDocumentConserveSonNomAccentue() throws Exception {
        when(documentService.telecharger(42L, 7L)).thenReturn(new DocumentTelechargement(
                "résultats.pdf", "application/pdf", PDF.length, new ByteArrayResource(PDF)));

        mockMvc.perform(get("/api/consultations/42/documents/7").with(connecte(Role.MEDECIN)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        containsString("filename*=UTF-8''r%C3%A9sultats.pdf")))
                .andExpect(content().bytes(PDF));
    }

    @Test
    void supprimerUnDocumentRetourne204() throws Exception {
        mockMvc.perform(delete("/api/consultations/42/documents/7").with(connecte(Role.MEDECIN)))
                .andExpect(status().isNoContent());

        verify(documentService).supprimer(42L, 7L);
    }

    @Test
    void uneSecretaireNAPasAccesAuxDocuments() throws Exception {
        mockMvc.perform(get("/api/consultations/42/documents").with(connecte(Role.SECRETAIRE)))
                .andExpect(status().isForbidden());
        verifyNoInteractions(documentService);
    }
}
