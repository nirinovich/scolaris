package app.scolaris.report;

import app.scolaris.grade.model.Bulletin;
import app.scolaris.grade.model.Bulletin.LigneNote;
import app.scolaris.payment.model.Echeance;
import app.scolaris.payment.model.PlanScolarite;
import app.scolaris.payment.model.Versement;
import app.scolaris.payment.service.PaymentService;
import org.openpdf.text.*;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Generates PDF bulletins using OpenPDF.
 * Creates an A4 document with school header, student info,
 * grades table, and class rank footer.
 */
public class BulletinReportService {

    private static final String SCHOOL_NAME = "SCOLARIS — Établissement Scolaire";
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    // Colors
    private static final Color HEADER_BG = new Color(41, 65, 122);
    private static final Color HEADER_FG = Color.WHITE;
    private static final Color ALT_ROW_BG = new Color(240, 240, 250);
    private static final Color BORDER_COLOR = new Color(180, 180, 200);

    /**
     * Generates a PDF bulletin as a byte array.
     * @param bulletin the computed bulletin data
     * @return PDF content as byte[]
     */
    public byte[] generate(Bulletin bulletin) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();

        Document document = new Document(PageSize.A4, 40, 40, 40, 40);
        try {
            PdfWriter.getInstance(document, baos);
            document.open();

            addHeader(document, bulletin);
            document.add(Chunk.NEWLINE);
            addStudentInfo(document, bulletin);
            document.add(Chunk.NEWLINE);
            addGradesTable(document, bulletin);
            document.add(Chunk.NEWLINE);
            addSummary(document, bulletin);
            addFooter(document);

        } catch (DocumentException e) {
            throw new RuntimeException("Erreur lors de la génération du PDF", e);
        } finally {
            document.close();
        }

        return baos.toByteArray();
    }

    private void addHeader(Document document, Bulletin bulletin) throws DocumentException {
        // School name
        Font schoolFont = new Font(Font.HELVETICA, 18, Font.BOLD, HEADER_BG);
        Paragraph schoolPara = new Paragraph(SCHOOL_NAME, schoolFont);
        schoolPara.setAlignment(Element.ALIGN_CENTER);
        document.add(schoolPara);

        // Bulletin title
        Font titleFont = new Font(Font.HELVETICA, 14, Font.BOLD);
        String title = "BULLETIN DE NOTES";
        if (bulletin.getPeriodeLibelle() != null) {
            title += " — " + bulletin.getPeriodeLibelle();
        }
        Paragraph titlePara = new Paragraph(title, titleFont);
        titlePara.setAlignment(Element.ALIGN_CENTER);
        titlePara.setSpacingBefore(8);
        document.add(titlePara);

        // Date
        Font dateFont = new Font(Font.HELVETICA, 9, Font.ITALIC, Color.GRAY);
        Paragraph datePara = new Paragraph("Édité le " + LocalDate.now().format(DATE_FMT), dateFont);
        datePara.setAlignment(Element.ALIGN_CENTER);
        document.add(datePara);
    }

    private void addStudentInfo(Document document, Bulletin bulletin) throws DocumentException {
        Font labelFont = new Font(Font.HELVETICA, 10, Font.BOLD);
        Font valueFont = new Font(Font.HELVETICA, 10, Font.NORMAL);

        PdfPTable infoTable = new PdfPTable(2);
        infoTable.setWidthPercentage(100);
        infoTable.setWidths(new float[]{1, 2});

        addInfoRow(infoTable, "Élève :", bulletin.getEleveNom() != null ? bulletin.getEleveNom() : "—", labelFont, valueFont);
        addInfoRow(infoTable, "Classe :", bulletin.getClasseLibelle() != null ? bulletin.getClasseLibelle() : "—", labelFont, valueFont);
        addInfoRow(infoTable, "Période :", bulletin.getPeriodeLibelle() != null ? bulletin.getPeriodeLibelle() : "—", labelFont, valueFont);

        document.add(infoTable);
    }

    private void addInfoRow(PdfPTable table, String label, String value, Font labelFont, Font valueFont) {
        PdfPCell labelCell = new PdfPCell(new Phrase(label, labelFont));
        labelCell.setBorder(Rectangle.NO_BORDER);
        labelCell.setPaddingBottom(4);
        table.addCell(labelCell);

        PdfPCell valueCell = new PdfPCell(new Phrase(value, valueFont));
        valueCell.setBorder(Rectangle.NO_BORDER);
        valueCell.setPaddingBottom(4);
        table.addCell(valueCell);
    }

    private void addGradesTable(Document document, Bulletin bulletin) throws DocumentException {
        PdfPTable table = new PdfPTable(4);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{3, 1, 1.2f, 1.2f});

        // Header row
        Font headerFont = new Font(Font.HELVETICA, 10, Font.BOLD, HEADER_FG);
        addHeaderCell(table, "Matière", headerFont);
        addHeaderCell(table, "Coeff.", headerFont);
        addHeaderCell(table, "Note / 20", headerFont);
        addHeaderCell(table, "Moy. Classe", headerFont);

        // Data rows
        Font dataFont = new Font(Font.HELVETICA, 10, Font.NORMAL);
        Font absentFont = new Font(Font.HELVETICA, 10, Font.ITALIC, Color.GRAY);

        boolean alternate = false;
        for (LigneNote ligne : bulletin.getLignes()) {
            Color rowBg = alternate ? ALT_ROW_BG : Color.WHITE;

            addDataCell(table, ligne.getMatiereNom(), dataFont, rowBg);
            addDataCell(table, String.valueOf(ligne.getCoefficient()), dataFont, rowBg);

            if (ligne.getNote() != null) {
                addDataCell(table, ligne.getNote().toPlainString(), dataFont, rowBg);
            } else {
                addDataCell(table, "—", absentFont, rowBg);
            }

            if (ligne.getMoyenneClasse() != null) {
                addDataCell(table, ligne.getMoyenneClasse().toPlainString(), dataFont, rowBg);
            } else {
                addDataCell(table, "—", absentFont, rowBg);
            }

            alternate = !alternate;
        }

        document.add(table);
    }

    private void addHeaderCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(HEADER_BG);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setPadding(6);
        cell.setBorderColor(BORDER_COLOR);
        table.addCell(cell);
    }

    private void addDataCell(PdfPTable table, String text, Font font, Color bg) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(bg);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setPadding(5);
        cell.setBorderColor(BORDER_COLOR);
        table.addCell(cell);
    }

    private void addSummary(Document document, Bulletin bulletin) throws DocumentException {
        Font summaryLabelFont = new Font(Font.HELVETICA, 12, Font.BOLD, HEADER_BG);
        Font summaryValueFont = new Font(Font.HELVETICA, 12, Font.BOLD);

        PdfPTable summaryTable = new PdfPTable(2);
        summaryTable.setWidthPercentage(60);
        summaryTable.setHorizontalAlignment(Element.ALIGN_RIGHT);

        // Weighted average
        PdfPCell avgLabel = new PdfPCell(new Phrase("Moyenne pondérée :", summaryLabelFont));
        avgLabel.setBorder(Rectangle.TOP);
        avgLabel.setBorderColor(HEADER_BG);
        avgLabel.setPadding(6);
        summaryTable.addCell(avgLabel);

        String avgStr = bulletin.getMoyennePonderee() != null
                ? bulletin.getMoyennePonderee().toPlainString() + " / 20"
                : "—";
        PdfPCell avgValue = new PdfPCell(new Phrase(avgStr, summaryValueFont));
        avgValue.setBorder(Rectangle.TOP);
        avgValue.setBorderColor(HEADER_BG);
        avgValue.setPadding(6);
        avgValue.setHorizontalAlignment(Element.ALIGN_RIGHT);
        summaryTable.addCell(avgValue);

        // Rank
        PdfPCell rankLabel = new PdfPCell(new Phrase("Rang :", summaryLabelFont));
        rankLabel.setBorder(Rectangle.NO_BORDER);
        rankLabel.setPadding(6);
        summaryTable.addCell(rankLabel);

        String rankStr = bulletin.getRang() > 0
                ? bulletin.getRang() + " / " + bulletin.getTotalEleves()
                : "—";
        PdfPCell rankValue = new PdfPCell(new Phrase(rankStr, summaryValueFont));
        rankValue.setBorder(Rectangle.NO_BORDER);
        rankValue.setPadding(6);
        rankValue.setHorizontalAlignment(Element.ALIGN_RIGHT);
        summaryTable.addCell(rankValue);

        document.add(summaryTable);
    }

    private void addFooter(Document document) throws DocumentException {
        document.add(Chunk.NEWLINE);
        document.add(Chunk.NEWLINE);

        Font footerFont = new Font(Font.HELVETICA, 8, Font.ITALIC, Color.GRAY);
        Paragraph footer = new Paragraph(
                "Document généré automatiquement par Scolaris. " +
                "Ce bulletin est informatif et ne constitue pas un document officiel sans le cachet de l'établissement.",
                footerFont);
        footer.setAlignment(Element.ALIGN_CENTER);
        document.add(footer);
    }

    // ── Payment Summary PDF ─────────────────────────────────────────────

    private static final NumberFormat CURRENCY = NumberFormat.getNumberInstance(Locale.FRANCE);

    /**
     * Generates a PDF payment summary for a student's tuition plan.
     *
     * @param plan      the student's tuition plan
     * @param echeances the list of instalments
     * @param eleveNom  student full name
     * @param classeNom class name
     * @return PDF content as byte[]
     */
    public byte[] generatePaymentSummary(PlanScolarite plan, List<Echeance> echeances,
                                          String eleveNom, String classeNom) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 40, 40, 40, 40);

        try {
            PdfWriter.getInstance(document, baos);
            document.open();

            // Header
            Font schoolFont = new Font(Font.HELVETICA, 18, Font.BOLD, HEADER_BG);
            Paragraph schoolPara = new Paragraph(SCHOOL_NAME, schoolFont);
            schoolPara.setAlignment(Element.ALIGN_CENTER);
            document.add(schoolPara);

            Font titleFont = new Font(Font.HELVETICA, 14, Font.BOLD);
            Paragraph titlePara = new Paragraph("RELEVÉ DE SCOLARITÉ", titleFont);
            titlePara.setAlignment(Element.ALIGN_CENTER);
            titlePara.setSpacingBefore(8);
            document.add(titlePara);

            Font dateFont = new Font(Font.HELVETICA, 9, Font.ITALIC, Color.GRAY);
            Paragraph datePara = new Paragraph("Édité le " + LocalDate.now().format(DATE_FMT), dateFont);
            datePara.setAlignment(Element.ALIGN_CENTER);
            document.add(datePara);

            document.add(Chunk.NEWLINE);

            // Student info
            Font labelFont = new Font(Font.HELVETICA, 10, Font.BOLD);
            Font valueFont = new Font(Font.HELVETICA, 10, Font.NORMAL);

            PdfPTable infoTable = new PdfPTable(2);
            infoTable.setWidthPercentage(100);
            infoTable.setWidths(new float[]{1, 2});
            addInfoRow(infoTable, "Élève :", eleveNom != null ? eleveNom : "—", labelFont, valueFont);
            addInfoRow(infoTable, "Classe :", classeNom != null ? classeNom : "—", labelFont, valueFont);
            addInfoRow(infoTable, "Montant total :", formatMoney(plan.getMontantTotal()), labelFont, valueFont);
            addInfoRow(infoTable, "Statut du plan :", plan.getStatut().name(), labelFont, valueFont);
            if (plan.getStatut() == PlanScolarite.Statut.EXONERE && plan.getNoteExoneration() != null) {
                addInfoRow(infoTable, "Note d'exonération :", plan.getNoteExoneration(), labelFont, valueFont);
            }
            document.add(infoTable);

            document.add(Chunk.NEWLINE);

            // Instalment table
            Font sectionFont = new Font(Font.HELVETICA, 12, Font.BOLD, HEADER_BG);
            document.add(new Paragraph("Échéancier", sectionFont));
            document.add(Chunk.NEWLINE);

            PdfPTable echeanceTable = new PdfPTable(4);
            echeanceTable.setWidthPercentage(100);
            echeanceTable.setWidths(new float[]{2, 1.5f, 1.5f, 1.2f});

            Font headerFont = new Font(Font.HELVETICA, 10, Font.BOLD, HEADER_FG);
            addHeaderCell(echeanceTable, "Date", headerFont);
            addHeaderCell(echeanceTable, "Montant", headerFont);
            addHeaderCell(echeanceTable, "Payé", headerFont);
            addHeaderCell(echeanceTable, "Statut", headerFont);

            Font dataFont = new Font(Font.HELVETICA, 10, Font.NORMAL);
            boolean alternate = false;
            BigDecimal totalPaid = BigDecimal.ZERO;

            for (Echeance ech : echeances) {
                Color rowBg = alternate ? ALT_ROW_BG : Color.WHITE;
                addDataCell(echeanceTable, ech.getDateEcheance() != null
                        ? ech.getDateEcheance().format(DATE_FMT) : "—", dataFont, rowBg);
                addDataCell(echeanceTable, formatMoney(ech.getMontant()), dataFont, rowBg);
                BigDecimal paid = ech.getMontantPaye() != null ? ech.getMontantPaye() : BigDecimal.ZERO;
                totalPaid = totalPaid.add(paid);
                addDataCell(echeanceTable, formatMoney(paid), dataFont, rowBg);
                addDataCell(echeanceTable, ech.getStatut().name(), dataFont, rowBg);
                alternate = !alternate;
            }

            document.add(echeanceTable);
            document.add(Chunk.NEWLINE);

            // Summary
            PdfPTable summaryTable = new PdfPTable(2);
            summaryTable.setWidthPercentage(60);
            summaryTable.setHorizontalAlignment(Element.ALIGN_RIGHT);

            Font summaryLabel = new Font(Font.HELVETICA, 11, Font.BOLD, HEADER_BG);
            Font summaryValue = new Font(Font.HELVETICA, 11, Font.BOLD);

            PdfPCell lbl1 = new PdfPCell(new Phrase("Total payé :", summaryLabel));
            lbl1.setBorder(Rectangle.TOP);
            lbl1.setBorderColor(HEADER_BG);
            lbl1.setPadding(6);
            summaryTable.addCell(lbl1);

            PdfPCell val1 = new PdfPCell(new Phrase(formatMoney(totalPaid), summaryValue));
            val1.setBorder(Rectangle.TOP);
            val1.setBorderColor(HEADER_BG);
            val1.setPadding(6);
            val1.setHorizontalAlignment(Element.ALIGN_RIGHT);
            summaryTable.addCell(val1);

            BigDecimal balance = plan.getMontantTotal().subtract(totalPaid);
            PdfPCell lbl2 = new PdfPCell(new Phrase("Solde restant :", summaryLabel));
            lbl2.setBorder(Rectangle.NO_BORDER);
            lbl2.setPadding(6);
            summaryTable.addCell(lbl2);

            Font balanceFont = balance.compareTo(BigDecimal.ZERO) > 0
                    ? new Font(Font.HELVETICA, 11, Font.BOLD, new Color(198, 40, 40))
                    : new Font(Font.HELVETICA, 11, Font.BOLD, new Color(46, 125, 50));
            PdfPCell val2 = new PdfPCell(new Phrase(formatMoney(balance), balanceFont));
            val2.setBorder(Rectangle.NO_BORDER);
            val2.setPadding(6);
            val2.setHorizontalAlignment(Element.ALIGN_RIGHT);
            summaryTable.addCell(val2);

            document.add(summaryTable);

            // Footer
            addFooter(document);

        } catch (DocumentException e) {
            throw new RuntimeException("Erreur lors de la génération du relevé de scolarité", e);
        } finally {
            document.close();
        }

        return baos.toByteArray();
    }

    private String formatMoney(BigDecimal amount) {
        if (amount == null) return "0 DA";
        return CURRENCY.format(amount) + " DA";
    }
}
