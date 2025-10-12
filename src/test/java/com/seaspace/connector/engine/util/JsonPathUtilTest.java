package com.seaspace.connector.engine.util;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

class JsonPathUtilTest {

    private static final String SAMPLE_RESPONSE =
            """
            {
              \"Title\": \"Guardians of the Galaxy Vol. 2\",
              \"Year\": \"2017\",
              \"Ratings\": [
                { \"Source\": \"Internet Movie Database\", \"Value\": \"7.6/10\" },
                { \"Source\": \"Rotten Tomatoes\", \"Value\": \"85%\" },
                { \"Source\": \"Metacritic\", \"Value\": \"67/100\" }
              ]
            }
            """;

    @Test
    void shouldMapNestedArrayEntries() {
        Map<String, Object> responseMapping = Map.of(
                "title",
                "$.Title",
                "ratings",
                Map.of(
                        "extract",
                        "$.Ratings[*]",
                        "map",
                        Map.of(
                                "source", "$.Source",
                                "value", "$.Value")));

        JsonPathUtil.Extraction extraction = JsonPathUtil.extractAndMap(SAMPLE_RESPONSE, null, responseMapping);

        StepVerifier.create(toFlux(extraction))
                .expectNextMatches(item -> {
                    if (!"Guardians of the Galaxy Vol. 2".equals(item.get("title"))) {
                        return false;
                    }

                    Object ratings = item.get("ratings");
                    if (!(ratings instanceof List<?> ratingList) || ratingList.size() != 3) {
                        return false;
                    }

                    Object first = ratingList.get(0);
                    if (!(first instanceof Map<?, ?> firstMap)) {
                        return false;
                    }

                    return "Internet Movie Database".equals(firstMap.get("source"))
                            && "7.6/10".equals(firstMap.get("value"));
                })
                .verifyComplete();
    }

    @Test
    void shouldExtractNestedArrayPrimitiveValues() {
        Map<String, Object> responseMapping = new LinkedHashMap<>();
        responseMapping.put("title", "$.Title");
        responseMapping.put("ratingSources", Map.of("extract", "$.Ratings[*].Source"));

        JsonPathUtil.Extraction extraction = JsonPathUtil.extractAndMap(SAMPLE_RESPONSE, null, responseMapping);

        StepVerifier.create(toFlux(extraction))
                .expectNextMatches(item -> {
                    Object sources = item.get("ratingSources");
                    if (!(sources instanceof List<?> list) || list.size() != 3) {
                        return false;
                    }

                    return List.of("Internet Movie Database", "Rotten Tomatoes", "Metacritic")
                            .equals(list);
                })
                .verifyComplete();
    }

    @SuppressWarnings("unchecked")
    private Flux<Map<String, Object>> toFlux(JsonPathUtil.Extraction extraction) {
        return Flux.fromIterable(extraction.items()).map(item -> (Map<String, Object>) item);
    }
}
