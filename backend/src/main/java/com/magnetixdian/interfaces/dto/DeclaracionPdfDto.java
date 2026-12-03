package com.magnetixdian.interfaces.dto;

import java.util.Arrays;

/**
 * DTO para la respuesta del PDF de una declaración de impuestos.
 */
public record DeclaracionPdfDto(
        Long declaracionId,
        String contentType,
        byte[] content
) {
    public DeclaracionPdfDto(Long declaracionId, byte[] content) {
        this(declaracionId, "application/pdf", content);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof DeclaracionPdfDto that)) return false;
        return declaracionId.equals(that.declaracionId) &&
                contentType.equals(that.contentType) &&
                Arrays.equals(content, that.content);
    }

    @Override
    public int hashCode() {
        int result = declaracionId.hashCode();
        result = 31 * result + contentType.hashCode();
        result = 31 * result + Arrays.hashCode(content);
        return result;
    }
}