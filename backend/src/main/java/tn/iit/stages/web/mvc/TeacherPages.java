package tn.iit.stages.web.mvc;

import org.springframework.web.bind.annotation.ModelAttribute;
import tn.iit.stages.service.CurrentUserService;
import tn.iit.stages.service.CurrentUserService.CurrentUser;

/**
 * What every page of the teacher space needs.
 */
abstract class TeacherPages {

	private final CurrentUserService currentUser;

	TeacherPages(CurrentUserService currentUser) {
		this.currentUser = currentUser;
	}

	@ModelAttribute("space")
	String space() {
		return "teacher";
	}

	@ModelAttribute("user")
	CurrentUser user() {
		return currentUser.teacher();
	}

}
