package com.bookmybus.feedback.internal;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Writes a title and lines of fixed-width text as an A4 PDF. Writing the few PDF objects directly
 * avoids embedding a PDF library (and its imports) in this bundle.
 */
final class SimplePdf {

	private static final int LINES_PER_PAGE = 48;

	private final String title;
	private final List<String> lines;
	private final ByteArrayOutputStream out = new ByteArrayOutputStream();
	private final List<Integer> offsets = new ArrayList<>();

	SimplePdf(String title, List<String> lines) {
		this.title = title;
		this.lines = lines;
	}

	byte[] toBytes() {
		int pages = Math.max(1, (lines.size() + LINES_PER_PAGE - 1) / LINES_PER_PAGE);
		StringBuilder kids = new StringBuilder();
		for (int i = 0; i < pages; i++) {
			kids.append(5 + 2 * i).append(" 0 R ");
		}
		write("%PDF-1.4\n");
		object("<< /Type /Catalog /Pages 2 0 R >>");
		object("<< /Type /Pages /Kids [" + kids + "] /Count " + pages + " >>");
		object("<< /Type /Font /Subtype /Type1 /BaseFont /Courier /Encoding /WinAnsiEncoding >>");
		object("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>");
		for (int i = 0; i < pages; i++) {
			object("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 3 0 R /F2 4 0 R >> >>"
					+ " /Contents " + (6 + 2 * i) + " 0 R >>");
			String content = page(lines.subList(i * LINES_PER_PAGE, Math.min(lines.size(), (i + 1) * LINES_PER_PAGE)),
					i + 1, pages);
			object("<< /Length " + bytes(content).length + " >>\nstream\n" + content + "\nendstream");
		}
		int start = out.size();
		write("xref\n0 " + (offsets.size() + 1) + "\n0000000000 65535 f \n");
		for (int offset : offsets) {
			write(String.format("%010d 00000 n \n", offset));
		}
		write("trailer\n<< /Size " + (offsets.size() + 1) + " /Root 1 0 R >>\nstartxref\n" + start + "\n%%EOF\n");
		return out.toByteArray();
	}

	private String page(List<String> text, int number, int pages) {
		StringBuilder s = new StringBuilder("BT /F2 16 Tf 50 785 Td (" + escape(title) + ") Tj ET\n");
		s.append("BT /F1 10 Tf 14 TL 50 755 Td\n");
		text.forEach(line -> s.append('(').append(escape(line)).append(") Tj T*\n"));
		return s.append("ET\nBT /F1 9 Tf 50 40 Td (Page ").append(number).append(" of ").append(pages)
				.append(") Tj ET").toString();
	}

	private void object(String body) {
		offsets.add(out.size());
		write(offsets.size() + " 0 obj\n" + body + "\nendobj\n");
	}

	private void write(String text) {
		out.writeBytes(bytes(text));
	}

	private static byte[] bytes(String text) {
		return text.getBytes(StandardCharsets.ISO_8859_1); // characters outside Latin-1 become ?
	}

	private static String escape(String text) {
		return text.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)").replaceAll("[\r\n]+", " ");
	}
}
