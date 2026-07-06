package com.ticketly.ticketly.show;

import com.ticketly.ticketly.exception.AccessDeniedException;
import com.ticketly.ticketly.exception.EntityNotFoundException;
import com.ticketly.ticketly.show.internal.ShowRepository;
import com.ticketly.ticketly.ticket.TicketService;
import com.ticketly.ticketly.user.User;
import org.springframework.context.annotation.Lazy;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ShowService {

    private final ShowRepository showRepository;
    private final TicketService ticketService;

    public ShowService(ShowRepository showRepository, @Lazy TicketService ticketService) {
        this.showRepository = showRepository;
        this.ticketService = ticketService;
    }

    @Cacheable(value = "upcomingShows")
    public List<ShowResponse> getUpcomingShows() {
        return showRepository.findUpcomingShows(LocalDateTime.now()).stream()
            .map(ShowResponse::from)
            .toList();
    }

    @Cacheable(value = "pastShows")
    public List<ShowResponse> getPastShows() {
        return showRepository.findPastShows(LocalDateTime.now()).stream()
            .map(ShowResponse::from)
            .toList();
    }

    private Show getShowEntityById(Long id) {
        return showRepository.findByIdWithCreator(id)
            .orElseThrow(() -> new EntityNotFoundException("Show not found with id: " + id));
    }

    @Cacheable(value = "showDetails", key = "#id")
    public ShowResponse getShowById(Long id) {
        return ShowResponse.from(getShowEntityById(id));
    }

    public List<Show> searchShows(String query) {
        return showRepository.searchByKeyword(LocalDateTime.now(), query);
    }

    public Show getShowByIdWithLock(Long id) {
        return showRepository.findByIdWithLock(id)
            .orElseThrow(() -> new EntityNotFoundException("Show not found with id: " + id));
    }

    public void save(Show show) {
        showRepository.save(show);
    }

    public List<Show> findAll(Specification<Show> spec) {
        return showRepository.findAll(spec);
    }

    @CacheEvict(value = {"upcomingShows", "pastShows"}, allEntries = true)
    public Show createShow(String title, String description, LocalDateTime showDateTime,
                           String venue, Integer totalSeats, java.math.BigDecimal price, User createdBy) {
        Show show = new Show();
        show.setTitle(title);
        show.setDescription(description);
        show.setShowDateTime(showDateTime);
        show.setVenue(venue);
        show.setTotalSeats(totalSeats);
        show.setAvailableSeats(totalSeats);
        show.setPrice(price);
        show.setCreatedBy(createdBy);
        return showRepository.save(show);
    }

    @CacheEvict(value = {"upcomingShows", "pastShows", "showDetails"}, allEntries = true)
    public void deleteShow(Long showId, User user) {
        Show show = getShowEntityById(showId);
        if (!show.getCreatedBy().getId().equals(user.getId())) {
            throw new AccessDeniedException("You can only delete your own shows");
        }
        long bookedCount = ticketService.countBookedTickets(show);
        if (bookedCount > 0) {
            throw new IllegalStateException("Cannot delete show with active bookings");
        }
        showRepository.delete(show);
    }
}
