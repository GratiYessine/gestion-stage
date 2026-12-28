package tn.iit.stages.web.mvc;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import tn.iit.stages.dto.InternshipFilter;
import tn.iit.stages.service.CurrentUserService;
import tn.iit.stages.service.CurrentUserService.CurrentUser;
import tn.iit.stages.service.DashboardService;
import tn.iit.stages.service.InternshipService;

@Controller
@RequestMapping("/enseignant")
class TeacherController extends TeacherPages {

	private final DashboardService dashboards;

	private final InternshipService internships;

	TeacherController(CurrentUserService currentUser, DashboardService dashboards, InternshipService internships) {
		super(currentUser);
		this.dashboards = dashboards;
		this.internships = internships;
	}

	@GetMapping
	String dashboard(@ModelAttribute("user") CurrentUser user, Model model) {
		model.addAttribute("dashboard", dashboards.forTeacher(user.id()));
		return "teacher/dashboard";
	}

	@GetMapping("/etudiants")
	String students(@ModelAttribute("user") CurrentUser user, Model model) {
		model.addAttribute("internships", internships.search(InternshipFilter.supervisedBy(user.id())));
		return "teacher/students";
	}

	@GetMapping("/reunions")
	String meetings(@ModelAttribute("user") CurrentUser user, Model model) {
		model.addAttribute("meetings", dashboards.meetingsOf(user.id()));
		return "teacher/meetings";
	}

	@GetMapping("/stages/{id}")
	String internship(@PathVariable Long id, @RequestParam(defaultValue = "etapes") String onglet,
			@ModelAttribute("user") CurrentUser user, Model model) {
		model.addAttribute("internship", internships.getSupervised(id, user.id()));
		model.addAttribute("tab", InternshipTab.of(onglet));
		model.addAttribute("base", "/enseignant/stages/" + id);
		return "internship";
	}

}
