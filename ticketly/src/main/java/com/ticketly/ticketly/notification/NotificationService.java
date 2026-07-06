package com.ticketly.ticketly.notification;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.util.ByteArrayDataSource;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMailMessage;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;

@Service
public class NotificationService {

    private final JavaMailSender mailSender;

    public NotificationService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Async
    public void sendBookingConfirmation(String to, String showTitle, String seatNumber, String dateTime, String venue, byte[] pdfBytes) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);

            helper.setTo(to);
            helper.setSubject("Booking Confirmed - " + showTitle);
            helper.setText(String.format("""
                Your booking has been confirmed!
                
                Show: %s
                Date: %s
                Venue: %s
                Seat: %s
                
                Please find your ticket attached.
                Thank you for choosing Ticketly!
                """, showTitle, dateTime, venue, seatNumber));

            helper.addAttachment("ticket.pdf", new ByteArrayDataSource(pdfBytes, "application/pdf"));
            mailSender.send(message);
        } catch (jakarta.mail.MessagingException e) {
            throw new RuntimeException("Failed to send booking confirmation email", e);
        }

    }
}
