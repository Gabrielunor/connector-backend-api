package com.seaspace.connector.engine.util;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class TemplateUtil {

    private TemplateUtil() {
    }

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
            return text;
        }

        String resolved = text;
        for (Map.Entry<String, Object> entry : context.entrySet()) {
            resolved = replaceRecursive(resolved, entry.getKey(), entry.getValue());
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
