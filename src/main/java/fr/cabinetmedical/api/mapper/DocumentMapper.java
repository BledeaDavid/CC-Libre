package fr.cabinetmedical.api.mapper;

import fr.cabinetmedical.api.dto.DocumentDto;
import fr.cabinetmedical.api.entity.DocumentConsultation;
import org.springframework.stereotype.Component;

/**
 * Conversion {@link DocumentConsultation} vers {@link DocumentDto}.
 */
@Component
public class DocumentMapper implements DtoMapper<DocumentConsultation, DocumentDto> {

    @Override
    public DocumentDto toDto(DocumentConsultation document) {
        return new DocumentDto(
                document.getId(),
                document.getNomFichier(),
                document.getTypeContenu(),
                document.getTaille(),
                document.getDateAjout());
    }
}
