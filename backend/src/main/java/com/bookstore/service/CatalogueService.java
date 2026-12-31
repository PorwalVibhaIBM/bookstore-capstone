package com.bookstore.service;

import com.bookstore.domain.Book;
import com.bookstore.dto.Dtos.BookResponse;
import com.bookstore.dto.Dtos.BrandResponse;
import com.bookstore.dto.Dtos.CategoryResponse;
import com.bookstore.dto.Dtos.PageResponse;
import com.bookstore.repo.BookRepository;
import com.bookstore.repo.BrandRepository;
import com.bookstore.repo.CategoryRepository;
import com.bookstore.web.ApiException;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CatalogueService {

    private static final int MAX_PAGE_SIZE = 48;
    private static final int RELATED_LIMIT = 4;

    private final BookRepository books;
    private final CategoryRepository categories;
    private final BrandRepository brands;

    public CatalogueService(BookRepository books, CategoryRepository categories, BrandRepository brands) {
        this.books = books;
        this.categories = categories;
        this.brands = brands;
    }

    public List<CategoryResponse> categories() {
        return categories.findAllByOrderByNameAsc().stream().map(CategoryResponse::from).toList();
    }

    public List<BrandResponse> brands() {
        return brands.findAllByOrderByNameAsc().stream().map(BrandResponse::from).toList();
    }

    public PageResponse<BookResponse> search(Long categoryId, Long brandId, String q, String sort, int page,
                                             int size) {
        Specification<Book> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            if (brandId != null) {
                predicates.add(cb.equal(root.get("brand").get("id"), brandId));
            }
            if (q != null && !q.isBlank()) {
                String pattern = "%" + escapeLike(q.trim().toLowerCase(Locale.ROOT)) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern, '\\'),
                        cb.like(cb.lower(root.get("author")), pattern, '\\')));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                sortFor(sort));
        Page<Book> result = books.findAll(spec, pageable);
        return new PageResponse<>(result.getContent().stream().map(BookResponse::from).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    public BookResponse get(Long id) {
        return BookResponse.from(find(id));
    }

    public List<BookResponse> related(Long id) {
        Book book = find(id);
        return books.findRelated(book.getId(), book.getCategory().getId(), book.getBrand().getId(),
                        PageRequest.of(0, RELATED_LIMIT))
                .stream().map(BookResponse::from).toList();
    }

    private Book find(Long id) {
        return books.findById(id).orElseThrow(() -> ApiException.notFound("Book"));
    }

    private static Sort sortFor(String sort) {
        return switch (sort == null ? "" : sort) {
            case "price_asc" -> Sort.by("price").ascending().and(Sort.by("id"));
            case "price_desc" -> Sort.by("price").descending().and(Sort.by("id"));
            case "title" -> Sort.by("title").ascending().and(Sort.by("id"));
            default -> Sort.by("id").descending();
        };
    }

    private static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
