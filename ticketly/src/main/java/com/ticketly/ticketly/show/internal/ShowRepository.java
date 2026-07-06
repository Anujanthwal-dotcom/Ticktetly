package com.ticketly.ticketly.show.internal;

import com.ticketly.ticketly.show.Show;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ShowRepository extends JpaRepository<Show, Long>, JpaSpecificationExecutor<Show> {

    @Query("SELECT s FROM Show s JOIN FETCH s.createdBy WHERE s.showDateTime > :now ORDER BY s.showDateTime ASC")
    List<Show> findUpcomingShows(@Param("now") LocalDateTime now);

    @Query("SELECT s FROM Show s JOIN FETCH s.createdBy WHERE s.showDateTime < :now ORDER BY s.showDateTime DESC")
    List<Show> findPastShows(@Param("now") LocalDateTime now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Show s JOIN FETCH s.createdBy WHERE s.id = :id")
    Optional<Show> findByIdWithLock(@Param("id") Long id);

    @Query("""
        SELECT s FROM Show s JOIN FETCH s.createdBy
        WHERE s.showDateTime > :now
        AND (LOWER(s.title) LIKE LOWER(CONCAT('%', :query, '%'))
          OR LOWER(s.description) LIKE LOWER(CONCAT('%', :query, '%'))
          OR LOWER(s.venue) LIKE LOWER(CONCAT('%', :query, '%')))
        ORDER BY s.showDateTime ASC
        """)
    List<Show> searchByKeyword(@Param("now") LocalDateTime now, @Param("query") String query);

    @Query("SELECT s FROM Show s JOIN FETCH s.createdBy WHERE s.id = :id")
    Optional<Show> findByIdWithCreator(@Param("id") Long id);
}
