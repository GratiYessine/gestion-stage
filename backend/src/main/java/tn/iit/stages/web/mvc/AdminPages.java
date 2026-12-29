package tn.iit.stages.web.mvc;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ModelAttribute;
import tn.iit.stages.dto.CurrentUser;

/**
 * What every page of the administration space needs.
 */
abstract class AdminPages {

	@ModelAttribute("space")
	String space() {
		return "admin";
	}

	@ModelAttribute("user")
	CurrentUser user(@AuthenticationPrincipal CurrentUser user) {
		return user;
	}

}
