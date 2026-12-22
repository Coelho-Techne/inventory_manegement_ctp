package com.coelhotechne.inventory_management_ctp.modules.globalClass.crypto;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.springframework.stereotype.Component;

//Use com @Convert(converter = EncryptedStringConverter.class): grava cifrado e devolve o texto aberto
@Component
@Converter
public class EncryptedStringConverter implements AttributeConverter<String, String> {
    private final AesGcmCipher cipher;

    public EncryptedStringConverter(AesGcmCipher cipher) {
        this.cipher = cipher;
    }

    @Override
    public String convertToDatabaseColumn(String attribute) {
        return cipher.encrypt(attribute);
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        return cipher.decrypt(dbData);
    }
}
