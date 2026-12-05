package norkadev.com.catalog_service.search;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.Criteria;
import org.springframework.data.elasticsearch.core.query.CriteriaQuery;
import org.springframework.stereotype.Service;

/*Construye consultas dinámicas sobre Elasticsearch combinando:
• Búsqueda con tolerancia a errores tipográficos (fuzzy): Busca el texto q tanto en name como en description.
• Filtros exactos (is): Filtra solo productos activos (active = true) y por categoría exacta si se envía.
• Filtros de rango (greaterThanEqual / lessThanEqual): Filtra por precio mínimo y máximo.
*/

@Service
public class ProductSearchService {

    private final ElasticsearchOperations elasticsearchOperations;

    public ProductSearchService(ElasticsearchOperations elasticsearchOperations) {
        this.elasticsearchOperations = elasticsearchOperations;
    }

    public Page<ProductDocument> search(
            String queryText,
            String category,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Pageable pageable) {

        Pageable safePageable = pageable;
        if (pageable.getPageSize() > 100) {
            safePageable = PageRequest.of(pageable.getPageNumber(), 100, pageable.getSort());
        }

        Criteria criteria = new Criteria("active").is(true);

        if (queryText != null && !queryText.isBlank()) {
            String trimmed = queryText.trim();
            Criteria textCriteria = new Criteria("name").fuzzy(trimmed)
                    .or("description").fuzzy(trimmed);
            criteria = criteria.and(textCriteria);
        }

        if (category != null && !category.isBlank()) {
            criteria = criteria.and("category").is(category.trim());
        }

        if (minPrice != null) {
            criteria = criteria.and("price").greaterThanEqual(minPrice);
        }

        if (maxPrice != null) {
            criteria = criteria.and("price").lessThanEqual(maxPrice);
        }

        CriteriaQuery query = CriteriaQuery.builder(criteria)
                .withPageable(safePageable)
                .build();

        SearchHits<ProductDocument> searchHits = elasticsearchOperations.search(query, ProductDocument.class);
        List<ProductDocument> results = searchHits.getSearchHits().stream()
                .map(SearchHit::getContent)
                .toList();

        return new PageImpl<>(results, safePageable, searchHits.getTotalHits());
    }
}
