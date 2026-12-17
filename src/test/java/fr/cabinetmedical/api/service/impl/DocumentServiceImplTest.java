package fr.cabinetmedical.api.service.impl;

import fr.cabinetmedical.api.config.DocumentsProperties;
import fr.cabinetmedical.api.dto.DocumentDto;
import fr.cabinetmedical.api.entity.Consultation;
import fr.cabinetmedical.api.entity.DocumentConsultation;
import fr.cabinetmedical.api.entity.Medecin;
import fr.cabinetmedical.api.entity.Patient;
import fr.cabinetmedical.api.exception.FichierInvalideException;
import fr.cabinetmedical.api.exception.RessourceIntrouvableException;
import fr.cabinetmedical.api.exception.TypeFichierNonSupporteException;
import fr.cabinetmedical.api.mapper.DocumentMapper;
import fr.cabinetmedical.api.repository.ConsultationRepository;
import fr.cabinetmedical.api.repository.DocumentConsultationRepository;
import fr.cabinetmedical.api.service.DocumentTelechargement;
import fr.cabinetmedical.api.service.FichierEntrant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.InputStreamSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Tests unitaires de {@link DocumentServiceImpl} : contrôle des fichiers reçus, enregistrement en base
 * du document avec son contenu, téléchargement et suppression.
 */
@ExtendWith(MockitoExtension.class)
class DocumentServiceImplTest {

    private static final LocalDateTime MAINTENANT = LocalDateTime.of(2026, 6, 1, 8, 0);
    private static final byte[] PDF = "%PDF-1.7".getBytes(StandardCharsets.US_ASCII);

    @Mock
    private ConsultationRepository consultationRepository;
    @Mock
    private DocumentConsultationRepository documentRepository;

    private DocumentServiceImpl service;
    private Consultation consultation;

    @BeforeEach
    void preparer() {
        service = new DocumentServiceImpl(consultationRepository, documentRepository, new DocumentMapper(),
                new DocumentsProperties(Set.of("application/pdf", "text/plain")),
                Clock.fixed(MAINTENANT.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
        consultation = Consultation.historique(MAINTENANT.minusDays(1),
                new Patient("185057512345623", "Jean Dupont"), new Medecin("MED001", "Sophie Martin"));
    }

    @Test
    void joindreEnregistreLeDocumentAvecSonContenuEnBase() {
        when(consultationRepository.findById(7L)).thenReturn(Optional.of(consultation));
        when(documentRepository.save(any(DocumentConsultation.class))).thenAnswer(appel -> appel.getArgument(0));

        DocumentDto document = service.joindre(7L, new FichierEntrant("../../rapport <final>.pdf",
                "application/pdf; name=rapport.pdf", PDF.length, new ByteArrayResource(PDF)));

        assertThat(document.nomFichier()).isEqualTo("rapport _final_.pdf");
        assertThat(document.typeContenu()).isEqualTo("application/pdf");
        assertThat(document.taille()).isEqualTo(PDF.length);
        assertThat(document.dateAjout()).isEqualTo(MAINTENANT);
        ArgumentCaptor<DocumentConsultation> enregistre = ArgumentCaptor.forClass(DocumentConsultation.class);
        verify(documentRepository).save(enregistre.capture());
        assertThat(enregistre.getValue().getContenu()).isEqualTo(PDF);
        assertThat(enregistre.getValue().getConsultation()).isSameAs(consultation);
    }

    @Test
    void unTypeDeFichierNonAutoriseEstRefuseAvantToutEnregistrement() {
        when(consultationRepository.findById(7L)).thenReturn(Optional.of(consultation));
        FichierEntrant executable = new FichierEntrant(
                "outil.exe", "application/x-msdownload", 10, new ByteArrayResource(new byte[10]));

        assertThatThrownBy(() -> service.joindre(7L, executable))
                .isInstanceOf(TypeFichierNonSupporteException.class)
                .hasMessage("Type de fichier non autorisé : application/x-msdownload "
                        + "(types acceptés : application/pdf, text/plain)");
        verifyNoInteractions(documentRepository);
    }

    @Test
    void unFichierVideEstRefuse() {
        when(consultationRepository.findById(7L)).thenReturn(Optional.of(consultation));
        FichierEntrant vide = new FichierEntrant("vide.pdf", "application/pdf", 0, new ByteArrayResource(new byte[0]));

        assertThatThrownBy(() -> service.joindre(7L, vide))
                .isInstanceOf(FichierInvalideException.class)
                .hasMessage("Le fichier « vide.pdf » est vide");
        verifyNoInteractions(documentRepository);
    }

    @Test
    void unFichierIllisibleEstRefuse() {
        when(consultationRepository.findById(7L)).thenReturn(Optional.of(consultation));
        IOException panne = new IOException("connexion interrompue");
        InputStreamSource illisible = () -> {
            throw panne;
        };

        assertThatThrownBy(() -> service.joindre(7L, new FichierEntrant("cr.pdf", "application/pdf", 8, illisible)))
                .isInstanceOf(FichierInvalideException.class)
                .hasMessage("Le fichier reçu n'a pas pu être lu")
                .hasCause(panne);
        verifyNoInteractions(documentRepository);
    }

    @Test
    void joindreAUneConsultationInconnueEstRefuse() {
        when(consultationRepository.findById(99L)).thenReturn(Optional.empty());
        FichierEntrant fichier = new FichierEntrant("cr.txt", "text/plain", 2, new ByteArrayResource(new byte[2]));

        assertThatThrownBy(() -> service.joindre(99L, fichier)).isInstanceOf(RessourceIntrouvableException.class);
        verifyNoInteractions(documentRepository);
    }

    @Test
    void telechargerRetourneLesInformationsEtLeContenuEnregistre() throws IOException {
        DocumentConsultation document = new DocumentConsultation(consultation, "cr.pdf", "application/pdf", PDF, MAINTENANT);
        when(documentRepository.findByIdAndConsultationNumero(3L, 7L)).thenReturn(Optional.of(document));

        DocumentTelechargement telechargement = service.telecharger(7L, 3L);

        assertThat(telechargement.nomFichier()).isEqualTo("cr.pdf");
        assertThat(telechargement.typeContenu()).isEqualTo("application/pdf");
        assertThat(telechargement.taille()).isEqualTo(PDF.length);
        assertThat(telechargement.contenu().getContentAsByteArray()).isEqualTo(PDF);
    }

    @Test
    void unDocumentDUneAutreConsultationEstIntrouvable() {
        when(documentRepository.findByIdAndConsultationNumero(3L, 8L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.telecharger(8L, 3L))
                .isInstanceOf(RessourceIntrouvableException.class)
                .hasMessage("Document n°3 introuvable pour la consultation n°8");
    }

    @Test
    void supprimerEffaceLeDocumentEtSonContenu() {
        DocumentConsultation document = new DocumentConsultation(consultation, "cr.pdf", "application/pdf", PDF, MAINTENANT);
        when(documentRepository.findByIdAndConsultationNumero(3L, 7L)).thenReturn(Optional.of(document));

        service.supprimer(7L, 3L);

        verify(documentRepository).delete(document);
    }

    @Test
    void listerLesDocumentsDUneConsultationInconnueEstRefuse() {
        when(consultationRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.lister(99L)).isInstanceOf(RessourceIntrouvableException.class);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "compte-rendu.pdf             | compte-rendu.pdf",
            "../../etc/passwd             | passwd",
            "C:\\Users\\patient\\radio.png | radio.png",
            "rapport<1>?.txt              | rapport_1__.txt"})
    void leNomDuFichierEstReduitAUnNomSimpleEtSur(String nomRecu, String nomAttendu) {
        assertThat(DocumentServiceImpl.assainirNom(nomRecu)).isEqualTo(nomAttendu);
    }

    @Test
    void unNomTropLongEstTronqueEnConservantLExtension() {
        assertThat(DocumentServiceImpl.assainirNom("a".repeat(300) + ".pdf")).hasSize(255).endsWith(".pdf");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "dossier/"})
    void unNomDeFichierAbsentEstRefuse(String nomRecu) {
        assertThatThrownBy(() -> DocumentServiceImpl.assainirNom(nomRecu))
                .isInstanceOf(FichierInvalideException.class);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', nullValues = "NULL", value = {
            "text/plain; charset=UTF-8 | text/plain",
            "IMAGE/PNG                 | image/png",
            "pas-un-type               | ''",
            "NULL                      | ''"})
    void leTypeDeContenuEstNormaliseSansParametres(String typeRecu, String typeAttendu) {
        assertThat(DocumentServiceImpl.typeSansParametres(typeRecu)).isEqualTo(typeAttendu);
    }
}
