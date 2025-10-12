package com.seaspace.connector.domain.support;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TemplateUtil {
    private static final Logger log = LoggerFactory.getLogger(TemplateUtil.class);

    private TemplateUtil() {}

    public static Object applyTemplates(Object value, Map<String, Object> context) {
        if (value instanceof String str) {
            return resolveTemplates(str, context);
        }
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> resolved = new LinkedHashMap<>();
            map.forEach((k, v) -> resolved.put(k.toString(), applyTemplates(v, context)));
            return resolved;
        }
        if (value instanceof List<?> list) {
            return list.stream().map(item -> applyTemplates(item, context)).toList();
        }
        return value;
    }

    public static String resolveTemplates(String text, Map<String, Object> context) {
        if (text == null || context == null || context.isEmpty()) {
            log.debug("No template resolution needed: text={}, context={}", text, context);
            return text;
        }

        log.debug("Resolving templates in text: '{}' with context: {}", text, context);
        
        String resolved = text;
        for (Map.Entry<String, Object> entry : context.entrySet()) {
            resolved = replaceRecursive(resolved, entry.getKey(), entry.getValue());
        }
        
        // Check for unresolved templates
        if (resolved.contains("{{") && resolved.contains("}}")) {
            log.warn("Template resolution incomplete! Input: '{}' -> Output: '{}' with context: {}", text, resolved, context);
        } else {
            log.debug("Template resolution successful: '{}' -> '{}'", text, resolved);
        }
        
        return resolved;
    }

    private static String replaceRecursive(String text, String path, Object value) {
        if (value instanceof Map<?, ?> map) {
            String result = text;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                String childPath = path + "." + entry.getKey();
                result = replaceRecursive(result, childPath, entry.getValue());
            }
            return result;
        }

        if (value instanceof List<?> list) {
            String result = text;
            for (int i = 0; i < list.size(); i++) {
                Object item = list.get(i);
                String childPath = path + "[" + i + "]";
                result = replaceRecursive(result, childPath, item);
            }
            return result;
        }

        if (value != null) {
            String placeholder = "{{ " + path + " }}";
            return text.replace(placeholder, value.toString());
        }
        return text;
    }
}
