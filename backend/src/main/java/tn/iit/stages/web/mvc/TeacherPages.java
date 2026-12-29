package tn.iit.stages.web.mvc;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ModelAttribute;
import tn.iit.stages.dto.CurrentUser;

/**
 * What every page of the teacher space needs.
 */
abstract class TeacherPages {

	@ModelAttribute("space")
	String space() {
		return "teacher";
	}

	@ModelAttribute("user")
	CurrentUser user(@AuthenticationPrincipal CurrentUser user) {
		return user;
	}

}
