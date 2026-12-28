package tn.iit.stages.web.mvc;

import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * What every page of the administration space needs.
 */
abstract class AdminPages {

	@ModelAttribute("space")
	String space() {
		return "admin";
	}

}
