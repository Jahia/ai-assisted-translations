package org.jahia.community.translation.assisted.service.impl;

import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class TranslationData {

    private final Map<String, String> texts = new HashMap<>();
    private final Map<String, String> duplicates = new HashMap<>();
    private final Map<String, String> copiedReferences = new HashMap<>();
    private final String targetLanguage;

    public TranslationData() {
        this(null);
    }

    /**
     * @param targetLanguage the language the translations are written in
     */
    public TranslationData(String targetLanguage) {
        this.targetLanguage = targetLanguage;
    }

    public String getTargetLanguage() {
        return targetLanguage;
    }

    public boolean hasTextToTranslate() {
        return !MapUtils.isEmpty(texts);
    }

    public boolean hasTextToCopy() {
        return !MapUtils.isEmpty(copiedReferences);
    }

    public Map<String, String> getTexts() {
        return Collections.unmodifiableMap(texts);
    }

    public void trackText(String key, String text) {
        final Optional<Map.Entry<String, String>> duplicate = texts.entrySet().stream()
                .filter(e -> StringUtils.equals(text, e.getValue()))
                .findFirst();
        if (duplicate.isPresent()) {
            duplicates.put(key, duplicate.get().getKey());
        } else {
            texts.put(key, text);
        }
    }

    public Map<String, String> completeTranslations(Map<String, String> translations) {
        Map<String, String> result = new HashMap<>(translations);
        duplicates.forEach((key, ref) -> result.put(key, result.get(ref)));
        result.putAll(copiedReferences);
        return result;
    }

    public void trackCopiedValue(String key, String text) {
        copiedReferences.put(key, text);
    }

}
