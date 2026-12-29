package tn.iit.stages.dto;

import java.util.Locale;
import tn.iit.stages.domain.FileFormat;

/**
 * The size is in bytes.
 */
public record FileDetails(String name, FileFormat format, int size) {

	private static final int KILO = 1024;

	/**
	 * The size as shown in the pages, for example "2,4 Mo".
	 */
	public String readableSize() {
		if (size < KILO * KILO) {
			return Math.max(1, Math.round((double) size / KILO)) + " Ko";
		}
		return String.format(Locale.FRENCH, "%.1f Mo", (double) size / KILO / KILO);
	}

}
