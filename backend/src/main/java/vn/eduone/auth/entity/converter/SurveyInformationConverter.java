package vn.eduone.auth.entity.converter;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import vn.eduone.auth.entity.SurveyInformation;

@Converter
public class SurveyInformationConverter implements AttributeConverter<SurveyInformation, String> {
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public String convertToDatabaseColumn(SurveyInformation address) {
        try {
            return objectMapper.writeValueAsString(address);
        } catch (JacksonException jpe) {
            return null;
        }
    }

    @Override
    public SurveyInformation convertToEntityAttribute(String value) {
        try {
            return objectMapper.readValue(value, SurveyInformation.class);
        } catch (JacksonException e) {
            return null;
        }
    }
}
