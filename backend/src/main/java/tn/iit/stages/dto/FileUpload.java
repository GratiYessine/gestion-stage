package tn.iit.stages.dto;

import tn.iit.stages.domain.FileFormat;

/**
 * A file received from a browser. The name is only the last part of a path, without the
 * characters that would hide or reorder a part of it on screen.
 */
public record FileUpload(String name, byte[] content) {

	/** In bytes. */
	public static final int MAX_SIZE = FileFormat.MAX_SIZE;

	public FileUpload {
		name = name == null ? ""
				: name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1)
					.replaceAll("[\\p{Cntrl}\\u202A-\\u202E\\u2066-\\u2069]", "")
					.strip();
	}

}
