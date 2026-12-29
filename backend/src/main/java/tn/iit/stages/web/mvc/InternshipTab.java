package tn.iit.stages.web.mvc;

import java.util.Arrays;

/**
 * Sections of an internship page, chosen with the "onglet" parameter.
 */
enum InternshipTab {

	STEPS("etapes"), MEETINGS("reunions"), OBSERVATIONS("observations"), DELIVERABLES("livrables");

	private final String parameter;

	InternshipTab(String parameter) {
		this.parameter = parameter;
	}

	/**
	 * An unknown value opens the first section.
	 */
	static InternshipTab of(String parameter) {
		return Arrays.stream(values()).filter(tab -> tab.parameter.equals(parameter)).findFirst().orElse(STEPS);
	}

}
