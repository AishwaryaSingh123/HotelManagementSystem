package service;

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;
import model.BookingHistory;

import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class InvoiceService {

    public static String generateInvoice(BookingHistory booking) {
        try {
            // Optimized Path Logic: Use Desktop, fallback to project root if unavailable
            String home = System.getProperty("user.home");
            Path desktopPath = Paths.get(home, "Desktop");
            String fileName = "Invoice_" + booking.getCustomerName().replaceAll(" ", "_") + "_" + booking.getRoomNumber() + ".pdf";
            String dest;
            
            if (Files.exists(desktopPath) && Files.isWritable(desktopPath)) {
                dest = desktopPath.resolve(fileName).toString();
            } else {
                // Fallback to project root "invoices" folder
                Path localDir = Paths.get("invoices");
                if (!Files.exists(localDir)) Files.createDirectories(localDir);
                dest = localDir.resolve(fileName).toString();
            }

            Document document = new Document(PageSize.A4, 50, 50, 50, 50);
            PdfWriter.getInstance(document, new FileOutputStream(dest));
            document.open();

            // Fonts
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 24, BaseColor.DARK_GRAY);
            Font subFont = FontFactory.getFont(FontFactory.HELVETICA, 12, BaseColor.GRAY);
            Font tableHeaderFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, BaseColor.WHITE);
            Font tableBodyFont = FontFactory.getFont(FontFactory.HELVETICA, 12, BaseColor.BLACK);

            // Title
            Paragraph title = new Paragraph("THE OBEROI", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            Paragraph subTitle = new Paragraph("Luxury Hotel & Resorts\nOfficial Guest Invoice\n\n", subFont);
            subTitle.setAlignment(Element.ALIGN_CENTER);
            document.add(subTitle);

            // Details
            document.add(new Paragraph("Customer Name: " + booking.getCustomerName(), tableBodyFont));
            document.add(new Paragraph("Room Number: " + booking.getRoomNumber(), tableBodyFont));
            document.add(new Paragraph("Check-in: " + booking.getCheckInDate(), tableBodyFont));
            document.add(new Paragraph("Check-out: " + booking.getCheckOutDate(), tableBodyFont));
            document.add(new Paragraph("Generated On: " + LocalDate.now().format(DateTimeFormatter.ISO_DATE) + "\n\n", subFont));

            // Cost Table
            PdfPTable table = new PdfPTable(2);
            table.setWidthPercentage(100);
            table.setSpacingBefore(10f);
            table.setSpacingAfter(10f);

            PdfPCell c1 = new PdfPCell(new Phrase("Description", tableHeaderFont));
            c1.setBackgroundColor(new BaseColor(212, 175, 55)); // Gold
            c1.setPadding(8);
            table.addCell(c1);

            PdfPCell c2 = new PdfPCell(new Phrase("Amount", tableHeaderFont));
            c2.setBackgroundColor(new BaseColor(212, 175, 55));
            c2.setPadding(8);
            table.addCell(c2);

            table.addCell(new PdfPCell(new Phrase("Accommodation Charge", tableBodyFont)));
            table.addCell(new PdfPCell(new Phrase("$" + String.format("%.2f", booking.getBillAmount()), tableBodyFont)));

            document.add(table);

            Paragraph footer = new Paragraph("\nThank you for staying with us. We hope you enjoyed your luxury experience.", subFont);
            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);

            document.close();
            return dest;

        } catch (Exception e) {
            System.err.println("PDF ERROR: " + e.getMessage());
            return null;
        }
    }
}
