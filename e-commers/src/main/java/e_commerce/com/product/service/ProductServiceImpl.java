package e_commerce.com.product.service;

import e_commerce.com.category.entity.Category;
import e_commerce.com.category.repository.CategoryRepository;
import e_commerce.com.common.exception.ResourceNotFoundException;
import e_commerce.com.product.dto.ProductRequest;
import e_commerce.com.product.dto.ProductResponse;
import e_commerce.com.product.dto.ProductSearchRequest;
import e_commerce.com.product.entity.Product;
import e_commerce.com.product.repository.ProductRepository;
import e_commerce.com.product.specification.ProductSpecification;
import e_commerce.com.review.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ReviewRepository reviewRepository;

    @Override
    public ProductResponse createProduct(ProductRequest request) {

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Category not found"));

        Product product = Product.builder()
                .name(request.getName())
                .description(request.getDescription())
                .price(request.getPrice())
                .stock(request.getStock())
                .imageUrl(request.getImageUrl())
                .active(true)
                .category(category)
                .build();

        Product savedProduct = productRepository.save(product);

        return mapToResponse(savedProduct, 0.0, 0L);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductResponse> getAllProducts(Pageable pageable) {
        Page<Product> page = productRepository.findAll(pageable);
        Map<Long, RatingStats> statsMap = fetchRatingStats(page.getContent());
        return page.map(product -> {
            RatingStats stats = statsMap.getOrDefault(product.getId(), RatingStats.EMPTY);
            return mapToResponse(product, stats.avg(), stats.count());
        });
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {

        Product product = productRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product not found"));

        Map<Long, RatingStats> statsMap = fetchRatingStats(List.of(product));
        RatingStats stats = statsMap.getOrDefault(product.getId(), RatingStats.EMPTY);
        return mapToResponse(product, stats.avg(), stats.count());
    }

    @Override
    public ProductResponse updateProduct(Long id, ProductRequest request) {

        Product product = productRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product not found"));

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Category not found"));

        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setStock(request.getStock());
        product.setImageUrl(request.getImageUrl());
        product.setCategory(category);

        Product updatedProduct = productRepository.save(product);
        Map<Long, RatingStats> statsMap = fetchRatingStats(List.of(updatedProduct));
        RatingStats stats = statsMap.getOrDefault(updatedProduct.getId(), RatingStats.EMPTY);
        return mapToResponse(updatedProduct, stats.avg(), stats.count());
    }

    @Override
    public void deleteProduct(Long id) {

        Product product = productRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product not found"));

        productRepository.delete(product);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> searchProducts(ProductSearchRequest searchRequest) {
        Sort sort = buildSort(searchRequest.getSortBy(), searchRequest.getSortDir());
        List<Product> products = productRepository.findAll(
                ProductSpecification.buildSpecification(searchRequest),
                sort
        );
        Map<Long, RatingStats> statsMap = fetchRatingStats(products);

        return products.stream()
                .map(product -> {
                    RatingStats stats = statsMap.getOrDefault(product.getId(), RatingStats.EMPTY);
                    return mapToResponse(product, stats.avg(), stats.count());
                })
                .toList();
    }

    private Sort buildSort(String sortBy, String sortDir) {
        String field = (sortBy != null && List.of("id", "price", "name", "stock").contains(sortBy))
                ? sortBy
                : "id";
        Sort.Direction dir = "desc".equalsIgnoreCase(sortDir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        return Sort.by(dir, field);
    }

    private Map<Long, RatingStats> fetchRatingStats(List<Product> products) {
        if (products == null || products.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Long> ids = products.stream().map(Product::getId).toList();
        List<Object[]> rows = reviewRepository.findRatingStatsByProductIds(ids);
        if (rows == null || rows.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, RatingStats> map = new HashMap<>();
        for (Object[] row : rows) {
            Long productId = ((Number) row[0]).longValue();
            double avg = row[1] != null ? Math.round(((Number) row[1]).doubleValue() * 10.0) / 10.0 : 0.0;
            long count = row[2] != null ? ((Number) row[2]).longValue() : 0L;
            map.put(productId, new RatingStats(avg, count));
        }
        return map;
    }

    private ProductResponse mapToResponse(Product product, double averageRating, long reviewCount) {
        return ProductResponse.builder()
                .id(product.getId())
                .name(product.getName())
                .description(product.getDescription())
                .price(product.getPrice())
                .stock(product.getStock())
                .imageUrl(product.getImageUrl())
                .active(product.getActive())
                .categoryId(product.getCategory().getId())
                .categoryName(product.getCategory().getName())
                .averageRating(averageRating)
                .reviewCount(reviewCount)
                .build();
    }

    private record RatingStats(double avg, long count) {
        static final RatingStats EMPTY = new RatingStats(0.0, 0L);
    }
}
