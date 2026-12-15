package e_commerce.com.product.specification;

import e_commerce.com.product.dto.ProductSearchRequest;
import e_commerce.com.product.entity.Product;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public class ProductSpecification {

    public static Specification<Product> buildSpecification(ProductSearchRequest request) {

        return (root, query, criteriaBuilder) -> {

            List<Predicate> predicates = new ArrayList<>();

            if (request.getName() != null && !request.getName().isBlank()) {
                String pattern = "%" + request.getName().trim().toLowerCase() + "%";
                predicates.add(
                        criteriaBuilder.or(
                                criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), pattern),
                                criteriaBuilder.like(criteriaBuilder.lower(root.get("description")), pattern),
                                criteriaBuilder.like(criteriaBuilder.lower(root.get("category").get("name")), pattern)
                        )
                );
            }

            if (request.getCategoryId() != null) {
                predicates.add(
                        criteriaBuilder.equal(
                                root.get("category").get("id"),
                                request.getCategoryId()
                        )
                );
            }

            if (request.getMinPrice() != null) {
                predicates.add(
                        criteriaBuilder.greaterThanOrEqualTo(
                                root.get("price"),
                                request.getMinPrice()
                        )
                );
            }

            if (request.getMaxPrice() != null) {
                predicates.add(
                        criteriaBuilder.lessThanOrEqualTo(
                                root.get("price"),
                                request.getMaxPrice()
                        )
                );
            }

            if (request.getActive() != null) {
                predicates.add(
                        criteriaBuilder.equal(
                                root.get("active"),
                                request.getActive()
                        )
                );
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}
