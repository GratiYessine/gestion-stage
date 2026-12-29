package tn.iit.stages;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Small files that begin and are organised like the real ones.
 */
public final class TestFiles {

	public static final byte[] PDF = "%PDF-1.7\n1 0 obj\n<<>>\nendobj\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);

	public static final byte[] XLSX = zip("[Content_Types].xml", "xl/workbook.xml");

	public static final byte[] DOCX = zip("[Content_Types].xml", "word/document.xml");

	public static final byte[] XLS = olderOffice("Workbook");

	public static final byte[] DOC = olderOffice("WordDocument");

	private TestFiles() {
	}

	private static byte[] zip(String... entries) {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
			for (String entry : entries) {
				zip.putNextEntry(new ZipEntry(entry));
				zip.write("<xml/>".getBytes(StandardCharsets.US_ASCII));
			}
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
		return bytes.toByteArray();
	}

	private static byte[] olderOffice(String stream) {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		bytes.writeBytes(new byte[] { (byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0, (byte) 0xA1, (byte) 0xB1, 0x1A,
				(byte) 0xE1 });
		bytes.writeBytes(new byte[504]);
		bytes.writeBytes(stream.getBytes(StandardCharsets.UTF_16LE));
		return bytes.toByteArray();
	}

}
