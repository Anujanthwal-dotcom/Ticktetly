package com.ticketly.ticketly.ticket;

import com.ticketly.ticketly.show.Show;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;

@Service
public class TicketPdfService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MMM d, yyyy");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("h:mm a");

    public byte[] generateTicketPdf(Ticket ticket) {
        Show show = ticket.getShow();

        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A5);
            document.addPage(page);

            try (PDPageContentStream cs = new PDPageContentStream(document, page)) {
                float w = page.getMediaBox().getWidth();
                float y = page.getMediaBox().getHeight();

                cs.setStrokingColor(79, 70, 229);
                cs.setLineWidth(2f);
                cs.addRect(15, 15, w - 30, y - 30);
                cs.stroke();

                PDType1Font boldFont = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
                PDType1Font regularFont = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
                PDType1Font obliqueFont = new PDType1Font(Standard14Fonts.FontName.HELVETICA_OBLIQUE);

                cs.beginText();
                cs.setFont(boldFont, 22);
                cs.setLeading(28f);
                cs.newLineAtOffset(30, y - 45);
                cs.showText("TICKETLY");
                cs.setFont(regularFont, 10);
                cs.newLine();
                cs.showText("Booking Confirmation");
                cs.endText();

                cs.setStrokingColor(200, 200, 200);
                cs.moveTo(30, y - 75);
                cs.lineTo(w - 30, y - 75);
                cs.stroke();

                cs.beginText();
                cs.setFont(boldFont, 14);
                cs.newLineAtOffset(30, y - 105);
                cs.showText(show.getTitle());
                cs.endText();

                float infoY = y - 135;
                float lineHeight = 18f;

                cs.beginText();
                cs.setFont(regularFont, 10);
                cs.setLeading(lineHeight);
                cs.newLineAtOffset(30, infoY);
                cs.showText("Date:     " + show.getShowDateTime().format(DATE_FORMAT));
                cs.newLine();
                cs.showText("Time:     " + show.getShowDateTime().format(TIME_FORMAT));
                cs.newLine();
                cs.showText("Venue:    " + show.getVenue());
                cs.newLine();
                cs.showText("Seat:     " + ticket.getSeatNumber());
                cs.newLine();
                cs.showText("Ticket:   #" + ticket.getId());
                cs.endText();

                float userY = infoY - 80;
                cs.beginText();
                cs.setFont(regularFont, 9);
                cs.setLeading(14f);
                cs.newLineAtOffset(30, userY);
                cs.showText(ticket.getUser().getName());
                cs.newLine();
                cs.showText(ticket.getUser().getEmail());
                cs.endText();

                cs.beginText();
                cs.setFont(obliqueFont, 8);
                cs.newLineAtOffset(30, 35);
                cs.showText("Thank you for choosing Ticketly!");
                cs.endText();
            }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            document.save(baos);
            return baos.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Failed to generate ticket PDF", e);
        }
    }
}