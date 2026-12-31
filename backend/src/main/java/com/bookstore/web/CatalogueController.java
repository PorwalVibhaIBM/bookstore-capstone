package com.bookstore.web;

import com.bookstore.dto.Dtos.BookResponse;
import com.bookstore.dto.Dtos.BrandResponse;
import com.bookstore.dto.Dtos.CategoryResponse;
import com.bookstore.dto.Dtos.PageResponse;
import com.bookstore.service.CatalogueService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class CatalogueController {

    private final CatalogueService catalogue;

    public CatalogueController(CatalogueService catalogue) {
        this.catalogue = catalogue;
    }

    @GetMapping("/categories")
    public List<CategoryResponse> categories() {
        return catalogue.categories();
    }

    @GetMapping("/brands")
    public List<BrandResponse> brands() {
        return catalogue.brands();
    }

    /** sort: newest (default) | price_asc | price_desc | title */
    @GetMapping("/books")
    public PageResponse<BookResponse> books(@RequestParam(required = false) Long categoryId,
                                            @RequestParam(required = false) Long brandId,
                                            @RequestParam(required = false) String q,
                                            @RequestParam(required = false) String sort,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "12") int size) {
        return catalogue.search(categoryId, brandId, q, sort, page, size);
    }

    @GetMapping("/books/{id}")
    public BookResponse book(@PathVariable Long id) {
        return catalogue.get(id);
    }

    @GetMapping("/books/{id}/related")
    public List<BookResponse> related(@PathVariable Long id) {
        return catalogue.related(id);
    }
}
