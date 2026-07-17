package vn.eduone.logging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component
public class SensitiveDataMasker {

    private static final String MASK = "***MASKED***";
    private static final Set<String> SENSITIVE_KEYS = Set.of(
            "password",
            "passwordhash",
            "newpassword",
            "oldpassword",
            "secret",
            "clientsecret",
            "apikey",
            "api_key",
            "accesstoken",
            "access_token",
            "refreshtoken",
            "refresh_token",
            "token",
            "authorization",
            "idtoken",
            "id_token"
    );

    private final ObjectMapper objectMapper;

    public SensitiveDataMasker(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String maskText(String raw) {
        if (raw == null || raw.isBlank()) {
            return raw;
        }

        String trimmed = raw.trim();
        String jsonMasked = tryMaskJson(trimmed);
        if (jsonMasked != null) {
            return jsonMasked;
        }

        return maskKeyValueText(trimmed);
    }

    public Map<String, Object> maskContext(Map<String, Object> context) {
        if (context == null || context.isEmpty()) {
            return context;
        }

        Map<String, Object> masked = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : context.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            masked.put(key, maskValue(key, value));
        }
        return masked;
    }

    private Object maskValue(String key, Object value) {
        if (isSensitiveKey(key)) {
            return MASK;
        }
        if (value instanceof Map<?, ?> mapValue) {
            Map<String, Object> nested = new LinkedHashMap<>();
            for (Map.Entry<?, ?> nestedEntry : mapValue.entrySet()) {
                String nestedKey = String.valueOf(nestedEntry.getKey());
                nested.put(nestedKey, maskValue(nestedKey, nestedEntry.getValue()));
            }
            return nested;
        }
        if (value instanceof List<?> listValue) {
            List<Object> maskedList = new ArrayList<>(listValue.size());
            for (Object item : listValue) {
                maskedList.add(maskValue(key, item));
            }
            return maskedList;
        }
        if (value instanceof String stringValue) {
            return maskText(stringValue);
        }
        return value;
    }

    private String tryMaskJson(String raw) {
        try {
            JsonNode node = objectMapper.readTree(raw);
            maskJsonNode(node);
            return objectMapper.writeValueAsString(node);
        } catch (JsonProcessingException ex) {
            return null;
        }
    }

    private void maskJsonNode(JsonNode node) {
        if (node instanceof ObjectNode objectNode) {
            List<String> fieldNames = new ArrayList<>();
            objectNode.fieldNames().forEachRemaining(fieldNames::add);
            for (String fieldName : fieldNames) {
                JsonNode child = objectNode.get(fieldName);
                if (isSensitiveKey(fieldName)) {
                    objectNode.put(fieldName, MASK);
                } else {
                    maskJsonNode(child);
                }
            }
            return;
        }
        if (node instanceof ArrayNode arrayNode) {
            for (JsonNode item : arrayNode) {
                maskJsonNode(item);
            }
        }
    }

    private String maskKeyValueText(String raw) {
        String masked = raw;
        for (String key : SENSITIVE_KEYS) {
            masked = masked.replaceAll("(?i)(\"" + java.util.regex.Pattern.quote(key) + "\"\\s*:\\s*\")([^\"]*)(\")", "$1" + MASK + "$3");
            masked = masked.replaceAll("(?i)(" + java.util.regex.Pattern.quote(key) + "\\s*=\\s*)([^&\\s]+)", "$1" + MASK);
            masked = masked.replaceAll("(?i)(" + java.util.regex.Pattern.quote(key) + "\\s*:\\s*)([^,\\s]+)", "$1" + MASK);
        }
        return masked;
    }

    private boolean isSensitiveKey(String key) {
        if (key == null) {
            return false;
        }
        String normalized = key.replaceAll("[^A-Za-z0-9]", "").toLowerCase(Locale.ROOT);
        return SENSITIVE_KEYS.contains(normalized);
    }
}
