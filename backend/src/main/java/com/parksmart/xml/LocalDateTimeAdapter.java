package com.parksmart.xml;

import jakarta.xml.bind.annotation.adapters.XmlAdapter;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/** JAXB ne connaît pas java.time : cet adaptateur convertit LocalDateTime ⇄ xs:dateTime (ISO-8601). */
public class LocalDateTimeAdapter extends XmlAdapter<String, LocalDateTime> {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    @Override
    public LocalDateTime unmarshal(String value) {
        if (value == null || value.isBlank()) return null;
        String v = value.trim();
        try {
            return LocalDateTime.parse(v);
        } catch (DateTimeParseException e) {
            // Tolère un fuseau horaire éventuel (ex. 2026-12-03T10:00:00+01:00 ou ...Z)
            return OffsetDateTime.parse(v).toLocalDateTime();
        }
    }

    @Override
    public String marshal(LocalDateTime value) {
        return value == null ? null : value.format(FORMAT);
    }
}
