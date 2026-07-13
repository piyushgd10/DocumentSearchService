package com.example.searchservice.service;

import com.example.searchservice.model.Document;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.opensearch._types.FieldValue;
import org.opensearch.client.opensearch.core.SearchRequest;
import org.opensearch.client.opensearch.core.SearchResponse;
import org.opensearch.client.opensearch.core.search.Hit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;

@Service
public class SearchService {

    private static final Logger log = LoggerFactory.getLogger(SearchService.class);

    private final OpenSearchClient client;

    public SearchService(OpenSearchClient client) {
        this.client = client;
    }

    public List<Document> search(String tenantId, String query) throws IOException {
        String indexName = "doc_" + tenantId.toLowerCase();
        log.info("Searching index={} with query={}", indexName, query);

        SearchRequest request = SearchRequest.of(s -> s
                .index(indexName)
                .query(q -> q
                        .match(m -> m
                                .field("content")
                                .query(FieldValue.of(query))
                                .fuzziness("AUTO")
                        )
                )
        );

        SearchResponse<Document> response = client.search(request, Document.class);

        return response.hits().hits().stream()
                .map(Hit::source)
                .toList();
    }
}
