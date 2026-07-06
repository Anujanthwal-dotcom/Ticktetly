package com.ticketly.ticketly.ticket.internal;

import com.ticketly.ticketly.show.Show;
import com.ticketly.ticketly.ticket.Ticket;
import com.ticketly.ticketly.user.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    @Query("SELECT t FROM Ticket t JOIN FETCH t.show WHERE t.user = :user ORDER BY t.bookedAt DESC")
    List<Ticket> findByUserWithShow(@Param("user") User user);

    @Query("SELECT t FROM Ticket t JOIN FETCH t.show WHERE t.id = :id")
    Optional<Ticket> findByIdWithShow(@Param("id") Long id);

    List<Ticket> findByShow(Show show);

    long countByShowAndStatus(Show show, Ticket.TicketStatus status);

    Optional<Ticket> findByPaymentIntentId(String paymentIntentId);
}
