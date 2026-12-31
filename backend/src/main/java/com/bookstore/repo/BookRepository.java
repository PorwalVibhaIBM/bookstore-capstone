package com.bookstore.repo;

import com.bookstore.domain.Book;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookRepository extends JpaRepository<Book, Long>, JpaSpecificationExecutor<Book> {

    /** Locks rows in id order (avoids deadlocks) while stock is checked and decremented. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Book b where b.id in :ids order by b.id")
    List<Book> findAllForUpdate(@Param("ids") Collection<Long> ids);

    @Query("""
            select b from Book b
            where b.id <> :id and (b.category.id = :categoryId or b.brand.id = :brandId)
            order by case when b.category.id = :categoryId then 0 else 1 end, b.id
            """)
    List<Book> findRelated(@Param("id") Long id, @Param("categoryId") Long categoryId,
                           @Param("brandId") Long brandId, Pageable pageable);

    List<Book> findTop6ByStockGreaterThanOrderByIdDesc(int stock);

    @Query("select b from Book b where b.category.id in :categoryIds and b.id not in :ownedIds and b.stock > 0")
    List<Book> findInCategoriesExcluding(@Param("categoryIds") Collection<Long> categoryIds,
                                         @Param("ownedIds") Collection<Long> ownedIds);
}
