package com.bookstore.service;

import com.bookstore.domain.Book;
import com.bookstore.dto.Dtos.BookResponse;
import com.bookstore.repo.BookRepository;
import com.bookstore.repo.OrderRepository;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** "Recommended for you": books from the categories the customer buys most, excluding books already bought. */
@Service
@Transactional(readOnly = true)
public class RecommendationService {

    private static final int LIMIT = 6;

    private final OrderRepository orders;
    private final BookRepository books;

    public RecommendationService(OrderRepository orders, BookRepository books) {
        this.orders = orders;
        this.books = books;
    }

    public List<BookResponse> forUser(Long userId) {
        List<Book> purchased = orders.findPurchasedBooks(userId);
        if (purchased.isEmpty()) {
            return books.findTop6ByStockGreaterThanOrderByIdDesc(0).stream().map(BookResponse::from).toList();
        }
        Map<Long, Long> categoryCounts = purchased.stream()
                .collect(Collectors.groupingBy(b -> b.getCategory().getId(), Collectors.counting()));
        Set<Long> ownedIds = purchased.stream().map(Book::getId).collect(Collectors.toCollection(HashSet::new));

        Map<Long, Integer> rank = new HashMap<>();
        categoryCounts.entrySet().stream()
                .sorted(Map.Entry.<Long, Long>comparingByValue().reversed())
                .forEach(e -> rank.put(e.getKey(), rank.size()));

        return books.findInCategoriesExcluding(categoryCounts.keySet(), ownedIds).stream()
                .sorted(Comparator.<Book>comparingInt(b -> rank.get(b.getCategory().getId()))
                        .thenComparing(Book::getId, Comparator.reverseOrder()))
                .limit(LIMIT)
                .map(BookResponse::from)
                .toList();
    }
}
