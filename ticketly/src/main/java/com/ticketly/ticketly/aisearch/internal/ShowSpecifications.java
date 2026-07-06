package com.ticketly.ticketly.aisearch.internal;

import com.ticketly.ticketly.show.Show;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ShowSpecifications {

    public static Specification<Show> withCriteria(ShowSearchCriteria criteria) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            predicates.add(cb.greaterThan(root.get("showDateTime"), LocalDateTime.now()));

            if (criteria.keyword() != null && !criteria.keyword().isBlank()) {
                String pattern = "%" + criteria.keyword().toLowerCase() + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("title")), pattern),
                    cb.like(cb.lower(root.get("description")), pattern)
                ));
            }

            if (criteria.venue() != null && !criteria.venue().isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("venue")), "%" + criteria.venue().toLowerCase() + "%"));
            }

            if (criteria.minPrice() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), criteria.minPrice()));
            }

            if (criteria.maxPrice() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), criteria.maxPrice()));
            }

            if (criteria.dateFrom() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("showDateTime"), LocalDateTime.parse(criteria.dateFrom())));
            }

            if (criteria.dateTo() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("showDateTime"), LocalDateTime.parse(criteria.dateTo())));
            }

            query.orderBy(cb.asc(root.get("showDateTime")));

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
