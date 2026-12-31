package com.bookstore.service;

import com.bookstore.domain.Book;
import com.bookstore.domain.CartItem;
import com.bookstore.dto.Dtos.CartItemResponse;
import com.bookstore.dto.Dtos.CartResponse;
import com.bookstore.repo.BookRepository;
import com.bookstore.repo.CartItemRepository;
import com.bookstore.repo.UserRepository;
import com.bookstore.web.ApiException;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CartService {

    public static final int MAX_QUANTITY = 20;

    private final CartItemRepository carts;
    private final BookRepository books;
    private final UserRepository users;

    public CartService(CartItemRepository carts, BookRepository books, UserRepository users) {
        this.carts = carts;
        this.books = books;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public CartResponse get(Long userId) {
        return toResponse(carts.findByUserIdOrderById(userId));
    }

    @Transactional
    public CartResponse add(Long userId, Long bookId, int quantity) {
        Book book = books.findById(bookId).orElseThrow(() -> ApiException.notFound("Book"));
        CartItem item = carts.findByUserIdAndBookId(userId, bookId)
                .orElseGet(() -> new CartItem(users.getReferenceById(userId), book, 0));
        item.setQuantity(validQuantity(book, item.getQuantity() + quantity));
        carts.save(item);
        return get(userId);
    }

    @Transactional
    public CartResponse update(Long userId, Long bookId, int quantity) {
        CartItem item = carts.findByUserIdAndBookId(userId, bookId)
                .orElseThrow(() -> ApiException.notFound("Cart item"));
        item.setQuantity(validQuantity(item.getBook(), quantity));
        return get(userId);
    }

    @Transactional
    public CartResponse remove(Long userId, Long bookId) {
        carts.findByUserIdAndBookId(userId, bookId).ifPresent(carts::delete);
        carts.flush();
        return get(userId);
    }

    /** Used by "buy again": adds as many copies as are available, silently skipping sold-out books. */
    @Transactional
    public void addAvailable(Long userId, Book book, int quantity) {
        if (book.getStock() <= 0) {
            return;
        }
        CartItem item = carts.findByUserIdAndBookId(userId, book.getId())
                .orElseGet(() -> new CartItem(users.getReferenceById(userId), book, 0));
        int wanted = Math.min(item.getQuantity() + quantity, Math.min(book.getStock(), MAX_QUANTITY));
        item.setQuantity(wanted);
        carts.save(item);
    }

    private static int validQuantity(Book book, int quantity) {
        if (quantity > MAX_QUANTITY) {
            throw ApiException.badRequest("You can order at most " + MAX_QUANTITY + " copies of a book");
        }
        if (quantity > book.getStock()) {
            throw ApiException.conflict("Only " + book.getStock() + " copies of '" + book.getTitle()
                    + "' are available");
        }
        return quantity;
    }

    private static CartResponse toResponse(List<CartItem> items) {
        List<CartItemResponse> lines = items.stream().map(CartItemResponse::from).toList();
        BigDecimal subtotal = lines.stream().map(CartItemResponse::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        int count = items.stream().mapToInt(CartItem::getQuantity).sum();
        return new CartResponse(lines, subtotal, count);
    }
}
