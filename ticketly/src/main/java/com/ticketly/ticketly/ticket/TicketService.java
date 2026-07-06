package com.ticketly.ticketly.ticket;

import com.ticketly.ticketly.exception.EntityNotFoundException;
import com.ticketly.ticketly.exception.PaymentException;
import com.ticketly.ticketly.exception.SeatUnavailableException;
import com.ticketly.ticketly.notification.NotificationService;
import com.ticketly.ticketly.payment.PaymentService;
import com.ticketly.ticketly.show.Show;
import com.ticketly.ticketly.show.ShowService;
import com.ticketly.ticketly.storage.S3Service;
import com.ticketly.ticketly.ticket.internal.TicketRepository;
import com.ticketly.ticketly.user.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

@Service
public class TicketService {

    private static final Logger log = LoggerFactory.getLogger(TicketService.class);

    private final TicketRepository ticketRepository;
    private final ShowService showService;
    private final PaymentService paymentService;
    private final NotificationService notificationService;
    private final TicketPdfService ticketPdfService;
    private final S3Service s3Service;

    public TicketService(TicketRepository ticketRepository,
                         ShowService showService, PaymentService paymentService,
                         NotificationService notificationService,  TicketPdfService ticketPdfService, S3Service s3Service) {
        this.ticketRepository = ticketRepository;
        this.showService = showService;
        this.paymentService = paymentService;
        this.notificationService = notificationService;
        this.ticketPdfService = ticketPdfService;
        this.s3Service = s3Service;
    }

    public List<Ticket> getUserTickets(User user) {
        return ticketRepository.findByUserWithShow(user);
    }

    @Transactional
    @CacheEvict(value = "showDetails", key = "#showId")
    public Ticket bookTicket(Long showId, User user, String paymentIntentId) {
        if (ticketRepository.findByPaymentIntentId(paymentIntentId).isPresent()) {
            throw new PaymentException("Payment intent already used for a ticket");
        }

        Show show = showService.getShowByIdWithLock(showId);

        if (show.getAvailableSeats() <= 0) {
            throw new SeatUnavailableException("No available seats for this show");
        }

        long amountCents = show.getPrice().multiply(BigDecimal.valueOf(100))
            .setScale(0, RoundingMode.HALF_UP).longValue();
        paymentService.verifyPayment(paymentIntentId, amountCents, user.getEmail());

        long bookedCount = ticketRepository.countByShowAndStatus(show, Ticket.TicketStatus.BOOKED);
        int seatNumber = (int) bookedCount + 1;

        Ticket ticket = new Ticket();
        ticket.setShow(show);
        ticket.setUser(user);
        ticket.setSeatNumber(seatNumber);
        ticket.setStatus(Ticket.TicketStatus.BOOKED);
        ticket.setPaymentIntentId(paymentIntentId);

        show.setAvailableSeats(show.getAvailableSeats() - 1);
        showService.save(show);

        return ticketRepository.save(ticket);
    }

    public Ticket bookTicketWithPdf(Long showId, User user, String paymentIntentId) {
        Ticket ticket = bookTicket(showId, user, paymentIntentId);
        Show show = ticket.getShow();

        byte[] pdfBytes = ticketPdfService.generateTicketPdf(ticket);
        String pdfKey = s3Service.uploadPdf("tickets/" + ticket.getId() + ".pdf", pdfBytes);
        ticket.setTicketPdfUrl(pdfKey);
        ticketRepository.save(ticket);

        notificationService.sendBookingConfirmation(
            user.getEmail(),
            show.getTitle(),
            String.valueOf(ticket.getSeatNumber()),
            show.getShowDateTime().toString(),
            show.getVenue(),
            pdfBytes
        );

        return ticket;
    }

    public long countBookedTickets(Show show) {
        return ticketRepository.countByShowAndStatus(show, Ticket.TicketStatus.BOOKED);
    }

    public Ticket getTicketById(Long id) {
        return ticketRepository.findByIdWithShow(id)
            .orElseThrow(() -> new EntityNotFoundException("Ticket not found with id: " + id));
    }

    public void handleSucceededPayment(String paymentIntentId) {
        ticketRepository.findByPaymentIntentId(paymentIntentId)
            .ifPresentOrElse(
                ticket -> log.info("Ticket already booked for payment intent: {}", paymentIntentId),
                () -> log.warn("Orphan payment: no ticket found for succeeded payment intent: {}", paymentIntentId)
            );
    }

    @Transactional
    public void handleFailedPayment(String paymentIntentId) {
        Optional<Ticket> opt = ticketRepository.findByPaymentIntentId(paymentIntentId);
        if (opt.isEmpty()) {
            log.warn("No ticket found for failed payment: {}", paymentIntentId);
            return;
        }

        Ticket ticket = opt.get();
        if (ticket.getStatus() == Ticket.TicketStatus.CANCELLED) {
            return;
        }

        ticket.setStatus(Ticket.TicketStatus.CANCELLED);
        ticketRepository.save(ticket);

        Show show = ticket.getShow();
        show.setAvailableSeats(show.getAvailableSeats() + 1);
        showService.save(show);
    }

    @Transactional
    public void handleRefund(String paymentIntentId) {
        handleFailedPayment(paymentIntentId);
    }
}
