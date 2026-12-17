package fr.cabinetmedical.api.exception;

import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Gestion globale des exceptions de l'API.
 * <p>
 * Toutes les erreurs sont renvoyées au format <em>Problem Details</em> (RFC 9457,
 * {@code application/problem+json}) : statut, titre, détail lisible, URI de la requête et horodatage.
 * Les erreurs techniques de Spring MVC (JSON illisible, paramètre manquant, méthode non supportée…)
 * sont prises en charge par la classe parente {@link ResponseEntityExceptionHandler}.
 * </p>
 * <p>
 * Les erreurs inattendues sont journalisées avec leur pile d'appels mais leur détail n'est jamais
 * exposé au client.
 * </p>
 */
@RestControllerAdvice
public class GestionnaireExceptions extends ResponseEntityExceptionHandler {

    /** Nom de la propriété listant les erreurs de validation, par champ. */
    public static final String PROPRIETE_ERREURS = "erreurs";

    /** Nom de la propriété portant l'horodatage de l'erreur. */
    public static final String PROPRIETE_HORODATAGE = "horodatage";

    private static final Logger LOG = LoggerFactory.getLogger(GestionnaireExceptions.class);

    private static final String TITRE_REQUETE_INVALIDE = "Requête invalide";
    private static final String TITRE_CONFLIT = "Conflit";

    /** Titres français des erreurs techniques produites par Spring MVC, par code de statut. */
    private static final Map<Integer, String> TITRES_ERREURS_TECHNIQUES = Map.of(
            400, TITRE_REQUETE_INVALIDE,
            404, "Ressource introuvable",
            405, "Méthode non autorisée",
            406, "Format de réponse non disponible",
            413, "Contenu trop volumineux",
            415, "Type de contenu non supporté",
            500, "Erreur interne",
            503, "Service indisponible");

    /**
     * Ressource inexistante.
     *
     * @param ex exception levée
     * @return problème {@code 404}
     */
    @ExceptionHandler(RessourceIntrouvableException.class)
    public ProblemDetail gererRessourceIntrouvable(RessourceIntrouvableException ex) {
        return probleme(HttpStatus.NOT_FOUND, "Ressource introuvable", ex.getMessage());
    }

    /**
     * Opération incompatible avec l'état de la ressource.
     *
     * @param ex exception levée
     * @return problème {@code 409}
     */
    @ExceptionHandler(ConflitException.class)
    public ProblemDetail gererConflit(ConflitException ex) {
        return probleme(HttpStatus.CONFLICT, TITRE_CONFLIT, ex.getMessage());
    }

    /**
     * Règle métier non respectée.
     *
     * @param ex exception levée
     * @return problème {@code 422}
     */
    @ExceptionHandler(RegleMetierException.class)
    public ProblemDetail gererRegleMetier(RegleMetierException ex) {
        return probleme(HttpStatus.UNPROCESSABLE_ENTITY, "Règle métier non respectée", ex.getMessage());
    }

    /**
     * Fichier joint inexploitable.
     *
     * @param ex exception levée
     * @return problème {@code 400}
     */
    @ExceptionHandler(FichierInvalideException.class)
    public ProblemDetail gererFichierInvalide(FichierInvalideException ex) {
        return probleme(HttpStatus.BAD_REQUEST, "Fichier invalide", ex.getMessage());
    }

    /**
     * Type de fichier refusé.
     *
     * @param ex exception levée
     * @return problème {@code 415}
     */
    @ExceptionHandler(TypeFichierNonSupporteException.class)
    public ProblemDetail gererTypeFichierNonSupporte(TypeFichierNonSupporteException ex) {
        return probleme(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Type de fichier non supporté", ex.getMessage());
    }

    /**
     * Critère de tri inconnu dans les paramètres de pagination ({@code sort=...}).
     *
     * @param ex exception levée par Spring Data
     * @return problème {@code 400}
     */
    @ExceptionHandler(PropertyReferenceException.class)
    public ProblemDetail gererTriInvalide(PropertyReferenceException ex) {
        return probleme(HttpStatus.BAD_REQUEST, TITRE_REQUETE_INVALIDE,
                "Critère de tri inconnu : " + ex.getPropertyName());
    }

    /**
     * Contraintes de validation violées hors du corps de la requête.
     *
     * @param ex exception levée
     * @return problème {@code 400}
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail gererContrainteViolee(ConstraintViolationException ex) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        ex.getConstraintViolations().forEach(violation ->
                ajouterErreur(erreurs, violation.getPropertyPath().toString(), violation.getMessage()));
        return problemeValidation(erreurs);
    }

    /**
     * Modification concurrente ou contrainte d'intégrité violée en base.
     *
     * @param ex exception levée
     * @return problème {@code 409}
     */
    @ExceptionHandler({OptimisticLockingFailureException.class, DataIntegrityViolationException.class})
    public ProblemDetail gererConflitDonnees(RuntimeException ex) {
        LOG.warn("Conflit d'accès aux données : {}", ex.getClass().getSimpleName());
        return probleme(HttpStatus.CONFLICT, TITRE_CONFLIT,
                "L'opération est en conflit avec l'état actuel des données ; veuillez réessayer.");
    }

    /**
     * Échec d'authentification lors de la connexion (identifiants invalides, compte désactivé…).
     * Le message reste volontairement générique pour ne pas renseigner un attaquant.
     *
     * @param ex exception levée par Spring Security
     * @return problème {@code 401}
     */
    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail gererEchecAuthentification(AuthenticationException ex) {
        return probleme(HttpStatus.UNAUTHORIZED, "Authentification refusée", "Login ou mot de passe incorrect.");
    }

    /**
     * Accès refusé par la sécurité des méthodes ({@code @PreAuthorize}).
     *
     * @param ex exception levée par Spring Security
     * @return problème {@code 403}
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail gererAccesRefuse(AccessDeniedException ex) {
        return probleme(HttpStatus.FORBIDDEN, "Accès refusé",
                "Vos droits ne permettent pas d'effectuer cette opération.");
    }

    /**
     * Toute autre erreur : journalisée, mais sans divulgation de détail technique au client.
     *
     * @param ex exception inattendue
     * @return problème {@code 500}
     */
    @ExceptionHandler(Exception.class)
    public ProblemDetail gererErreurInattendue(Exception ex) {
        LOG.error("Erreur inattendue", ex);
        return probleme(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur interne", "Une erreur inattendue est survenue.");
    }

    /**
     * Corps de requête invalide ({@code @Valid @RequestBody}) : détail des erreurs par champ.
     */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                  HttpHeaders headers, HttpStatusCode status,
                                                                  WebRequest request) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        for (FieldError erreur : ex.getBindingResult().getFieldErrors()) {
            ajouterErreur(erreurs, erreur.getField(), erreur.getDefaultMessage());
        }
        ex.getBindingResult().getGlobalErrors()
                .forEach(erreur -> ajouterErreur(erreurs, erreur.getObjectName(), erreur.getDefaultMessage()));
        return handleExceptionInternal(ex, problemeValidation(erreurs), headers, status, request);
    }

    /**
     * Paramètres de requête invalides (contraintes posées sur {@code @RequestParam}, {@code @PathVariable}…).
     */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
                                                                            HttpHeaders headers,
                                                                            HttpStatusCode status,
                                                                            WebRequest request) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        ex.getParameterValidationResults().forEach(resultat -> {
            String parametre = resultat.getMethodParameter().getParameterName();
            resultat.getResolvableErrors()
                    .forEach(erreur -> ajouterErreur(erreurs, parametre, erreur.getDefaultMessage()));
        });
        ex.getCrossParameterValidationResults().stream()
                .map(MessageSourceResolvable::getDefaultMessage)
                .forEach(message -> ajouterErreur(erreurs, "requete", message));
        return handleExceptionInternal(ex, problemeValidation(erreurs), headers, status, request);
    }

    /**
     * Corps de requête absent ou JSON mal formé (y compris une date au mauvais format).
     */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
                                                                  HttpHeaders headers, HttpStatusCode status,
                                                                  WebRequest request) {
        ProblemDetail probleme = probleme(HttpStatus.BAD_REQUEST, "Requête illisible",
                "Le corps de la requête est absent ou n'est pas un JSON valide "
                        + "(format attendu des dates : AAAA-MM-JJTHH:MM:SS).");
        return handleExceptionInternal(ex, probleme, headers, status, request);
    }

    /**
     * Paramètre de chemin ou de requête d'un type inattendu (par exemple {@code /api/consultations/abc}).
     */
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException ex, HttpHeaders headers,
                                                        HttpStatusCode status, WebRequest request) {
        ProblemDetail probleme = probleme(HttpStatus.BAD_REQUEST, TITRE_REQUETE_INVALIDE,
                "La valeur « %s » n'est pas valide pour le paramètre « %s »."
                        .formatted(ex.getValue(), ex.getPropertyName()));
        return handleExceptionInternal(ex, probleme, headers, status, request);
    }

    /**
     * Point de passage commun des erreurs techniques gérées par Spring MVC (méthode non supportée,
     * ressource inconnue, fichier trop volumineux…). Leur détail est traduit par le {@code MessageSource}
     * ({@code messages.properties}) ; le titre par défaut (libellé anglais du statut HTTP) est remplacé
     * par son équivalent français et l'horodatage est ajouté, pour un format homogène sur toute l'API.
     */
    @Override
    protected ResponseEntity<Object> createResponseEntity(Object body, HttpHeaders headers,
                                                          HttpStatusCode statusCode, WebRequest request) {
        if (body instanceof ProblemDetail probleme) {
            HttpStatus statut = HttpStatus.resolve(statusCode.value());
            String titre = TITRES_ERREURS_TECHNIQUES.get(statusCode.value());
            if (statut != null && titre != null && statut.getReasonPhrase().equals(probleme.getTitle())) {
                probleme.setTitle(titre);
            }
            probleme.setProperty(PROPRIETE_HORODATAGE, Instant.now());
        }
        return super.createResponseEntity(body, headers, statusCode, request);
    }

    private static void ajouterErreur(Map<String, String> erreurs, String champ, String message) {
        erreurs.merge(String.valueOf(champ), String.valueOf(message), (premier, second) -> premier + " ; " + second);
    }

    private static ProblemDetail problemeValidation(Map<String, String> erreurs) {
        ProblemDetail probleme = probleme(HttpStatus.BAD_REQUEST, TITRE_REQUETE_INVALIDE,
                "La requête contient des données invalides.");
        probleme.setProperty(PROPRIETE_ERREURS, erreurs);
        return probleme;
    }

    private static ProblemDetail probleme(HttpStatus statut, String titre, String detail) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(statut, detail);
        probleme.setTitle(titre);
        probleme.setProperty(PROPRIETE_HORODATAGE, Instant.now());
        return probleme;
    }
}
