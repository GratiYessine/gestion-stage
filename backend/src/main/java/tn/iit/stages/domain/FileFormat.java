package tn.iit.stages.domain;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * Kinds of files that a student can attach to a deliverable.
 */
public enum FileFormat {

	PDF("application/pdf", "%PDF-", "%PDF-"),

	/** A zip archive that contains a workbook, unlike a Word document or any other archive. */
	XLSX("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "PK\u0003\u0004", "xl/workbook.xml"),

	/** The older Office container; the name of its workbook is written in UTF-16. */
	XLS("application/vnd.ms-excel", "\u00D0\u00CF\u0011\u00E0\u00A1\u00B1\u001A\u00E1",
			"W\0o\0r\0k\0b\0o\0o\0k\0");

	/** 10 MB, also the limit of an upload in application.yaml and of the database. */
	public static final int MAX_SIZE = 10 * 1024 * 1024;

	private final String mediaType;

	private final String start;

	private final String marker;

	FileFormat(String mediaType, String start, String marker) {
		this.mediaType = mediaType;
		this.start = start;
		this.marker = marker;
	}

	public String getMediaType() {
		return mediaType;
	}

	/**
	 * The format given by the extension, if the content confirms it. Renaming a file is not
	 * enough to have it accepted.
	 */
	public static Optional<FileFormat> of(String fileName, byte[] content) {
		String extension = fileName.substring(fileName.lastIndexOf('.') + 1).toUpperCase(Locale.ROOT);
		return Arrays.stream(values())
			.filter(format -> format.name().equals(extension) && format.matches(content))
			.findFirst();
	}

	private boolean matches(byte[] content) {
		// One character for each byte
		String bytes = new String(content, StandardCharsets.ISO_8859_1);
		return bytes.startsWith(start) && bytes.contains(marker);
	}

}
