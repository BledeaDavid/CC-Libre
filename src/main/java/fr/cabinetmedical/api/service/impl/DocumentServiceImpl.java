package fr.cabinetmedical.api.service.impl;

import fr.cabinetmedical.api.config.DocumentsProperties;
import fr.cabinetmedical.api.dto.DocumentDto;
import fr.cabinetmedical.api.entity.Consultation;
import fr.cabinetmedical.api.entity.DocumentConsultation;
import fr.cabinetmedical.api.exception.FichierInvalideException;
import fr.cabinetmedical.api.exception.RessourceIntrouvableException;
import fr.cabinetmedical.api.exception.TypeFichierNonSupporteException;
import fr.cabinetmedical.api.mapper.DocumentMapper;
import fr.cabinetmedical.api.repository.ConsultationRepository;
import fr.cabinetmedical.api.repository.DocumentConsultationRepository;
import fr.cabinetmedical.api.service.DocumentService;
import fr.cabinetmedical.api.service.DocumentTelechargement;
import fr.cabinetmedical.api.service.FichierEntrant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.InvalidMimeTypeException;
import org.springframework.util.MimeType;
import org.springframework.util.MimeTypeUtils;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Implémentation de la gestion des documents joints aux consultations.
 * <p>
 * Les documents et leur contenu sont enregistrés en base de données (voir {@link DocumentConsultation}).
 * Les fichiers sont contrôlés à l'entrée : nom assaini, type MIME autorisé, contenu non vide.
 * </p>
 */
@Service
@Transactional
public class DocumentServiceImpl implements DocumentService {

    private static final Logger LOG = LoggerFactory.getLogger(DocumentServiceImpl.class);
    private static final int LONGUEUR_MAX_NOM = 255;
    private static final Pattern CARACTERES_INTERDITS = Pattern.compile("[\\p{Cntrl}\"\\\\/:*?<>|]");

    private final ConsultationRepository consultationRepository;
    private final DocumentConsultationRepository documentRepository;
    private final DocumentMapper documentMapper;
    private final DocumentsProperties documentsProperties;
    private final Clock horloge;

    /**
     * Crée le service.
     *
     * @param consultationRepository accès aux consultations
     * @param documentRepository     accès aux documents
     * @param documentMapper         conversion en DTO
     * @param documentsProperties    configuration des documents (types autorisés)
     * @param horloge                horloge de l'application
     */
    public DocumentServiceImpl(ConsultationRepository consultationRepository,
                               DocumentConsultationRepository documentRepository,
                               DocumentMapper documentMapper,
                               DocumentsProperties documentsProperties,
                               Clock horloge) {
        this.consultationRepository = consultationRepository;
        this.documentRepository = documentRepository;
        this.documentMapper = documentMapper;
        this.documentsProperties = documentsProperties;
        this.horloge = horloge;
    }

    @Override
    public DocumentDto joindre(Long numeroConsultation, FichierEntrant fichier) {
        Consultation consultation = consultationRepository.findById(numeroConsultation)
                .orElseThrow(() -> new RessourceIntrouvableException("Consultation", numeroConsultation));
        String nomFichier = assainirNom(fichier.nomOriginal());
        String typeContenu = verifierType(fichier.typeContenu());
        byte[] donnees = lire(fichier);
        if (donnees.length == 0) {
            throw new FichierInvalideException("Le fichier « %s » est vide".formatted(nomFichier));
        }
        DocumentConsultation document = documentRepository.save(new DocumentConsultation(
                consultation, nomFichier, typeContenu, donnees, LocalDateTime.now(horloge)));
        LOG.info("Document n°{} ({}, {} octets) joint à la consultation n°{}",
                document.getId(), typeContenu, document.getTaille(), numeroConsultation);
        return documentMapper.toDto(document);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentDto> lister(Long numeroConsultation) {
        if (!consultationRepository.existsById(numeroConsultation)) {
            throw new RessourceIntrouvableException("Consultation", numeroConsultation);
        }
        return documentMapper.toDtoList(
                documentRepository.findByConsultationNumeroOrderByDateAjoutAscIdAsc(numeroConsultation));
    }

    @Override
    @Transactional(readOnly = true)
    public DocumentTelechargement telecharger(Long numeroConsultation, Long idDocument) {
        DocumentConsultation document = charger(numeroConsultation, idDocument);
        return new DocumentTelechargement(document.getNomFichier(), document.getTypeContenu(),
                document.getTaille(), new ByteArrayResource(document.getContenu()));
    }

    @Override
    public void supprimer(Long numeroConsultation, Long idDocument) {
        DocumentConsultation document = charger(numeroConsultation, idDocument);
        documentRepository.delete(document);
        LOG.info("Document n°{} de la consultation n°{} supprimé", idDocument, numeroConsultation);
    }

    private DocumentConsultation charger(Long numeroConsultation, Long idDocument) {
        return documentRepository.findByIdAndConsultationNumero(idDocument, numeroConsultation)
                .orElseThrow(() -> new RessourceIntrouvableException(
                        "Document n°%d introuvable pour la consultation n°%d".formatted(idDocument, numeroConsultation)));
    }

    private static byte[] lire(FichierEntrant fichier) {
        try (InputStream contenu = fichier.contenu().getInputStream()) {
            return contenu.readAllBytes();
        } catch (IOException e) {
            throw new FichierInvalideException("Le fichier reçu n'a pas pu être lu", e);
        }
    }

    private String verifierType(String typeDeclare) {
        String type = typeSansParametres(typeDeclare);
        if (!documentsProperties.autorise(type)) {
            throw new TypeFichierNonSupporteException("Type de fichier non autorisé : %s (types acceptés : %s)"
                    .formatted(type.isEmpty() ? "inconnu" : type,
                            String.join(", ", documentsProperties.typesAutorises().stream().sorted().toList())));
        }
        return type;
    }

    /**
     * Extrait le type MIME sans ses paramètres : {@code text/plain;charset=UTF-8} donne {@code text/plain}.
     *
     * @param typeDeclare type déclaré par le client, éventuellement {@code null}
     * @return le type normalisé, ou une chaîne vide s'il est absent ou invalide
     */
    static String typeSansParametres(String typeDeclare) {
        if (!StringUtils.hasText(typeDeclare)) {
            return "";
        }
        try {
            MimeType type = MimeTypeUtils.parseMimeType(typeDeclare);
            return type.getType() + "/" + type.getSubtype();
        } catch (InvalidMimeTypeException e) {
            return "";
        }
    }

    /**
     * Assainit le nom de fichier fourni par le client : seul le nom final est conservé (sans chemin),
     * les caractères de contrôle et réservés sont remplacés et la longueur est limitée.
     *
     * @param nomOriginal nom fourni par le client, éventuellement {@code null}
     * @return le nom assaini
     * @throws FichierInvalideException si le nom est absent
     */
    static String assainirNom(String nomOriginal) {
        String nom = StringUtils.getFilename(StringUtils.cleanPath(nomOriginal == null ? "" : nomOriginal));
        if (!StringUtils.hasText(nom)) {
            throw new FichierInvalideException("Le nom du fichier est absent");
        }
        String assaini = CARACTERES_INTERDITS.matcher(nom).replaceAll("_").strip();
        return assaini.length() > LONGUEUR_MAX_NOM
                ? assaini.substring(assaini.length() - LONGUEUR_MAX_NOM)
                : assaini;
    }
}
