package pl.edu.pwr.ztw.books.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.nio.charset.StandardCharsets;
import java.util.Map;

public class SafeMetaValidator implements ConstraintValidator<SafeMeta, Map<String, Object>> {

    private static final ObjectMapper MAPPER = new ObjectMapper().registerModule(new JavaTimeModule());

    private int maxKeys;
    private int maxBytes;

    @Override
    public void initialize(SafeMeta annotation) {
        this.maxKeys = annotation.maxKeys();
        this.maxBytes = annotation.maxBytes();
    }

    @Override
    public boolean isValid(Map<String, Object> value, ConstraintValidatorContext context) {
        if (value == null) return true;
        if (value.size() > maxKeys) return fail(context, "meta exceeds " + maxKeys + " keys");
        try {
            byte[] bytes = MAPPER.writeValueAsString(value).getBytes(StandardCharsets.UTF_8);
            if (bytes.length > maxBytes) return fail(context, "meta exceeds " + maxBytes + " bytes serialized");
        } catch (JsonProcessingException e) {
            return fail(context, "meta is not JSON-serialisable");
        }
        return true;
    }

    private boolean fail(ConstraintValidatorContext context, String msg) {
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(msg).addConstraintViolation();
        return false;
    }
}
