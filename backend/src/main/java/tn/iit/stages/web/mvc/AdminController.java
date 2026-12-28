package tn.iit.stages.web.mvc;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import tn.iit.stages.domain.InternshipStatus;
import tn.iit.stages.dto.InternshipFilter;
import tn.iit.stages.service.DashboardService;
import tn.iit.stages.service.DirectoryService;
import tn.iit.stages.service.InternshipService;

@Controller
@RequestMapping("/admin")
class AdminController extends AdminPages {

	private final DashboardService dashboards;

	private final InternshipService internships;

	private final DirectoryService directory;

	AdminController(DashboardService dashboards, InternshipService internships, DirectoryService directory) {
		this.dashboards = dashboards;
		this.internships = internships;
		this.directory = directory;
	}

	@GetMapping
	String dashboard(Model model) {
		model.addAttribute("dashboard", dashboards.forAdministrator());
		return "admin/dashboard";
	}

	@GetMapping("/stages")
	String internships(@ModelAttribute("filter") InternshipFilter filter, Model model) {
		model.addAttribute("internships", internships.search(filter));
		model.addAttribute("statuses", InternshipStatus.values());
		model.addAttribute("teachers", directory.teachers());
		return "admin/internships";
	}

	@GetMapping("/stages/{id}")
	String internship(@PathVariable Long id, @RequestParam(defaultValue = "etapes") String onglet, Model model) {
		model.addAttribute("internship", internships.get(id));
		model.addAttribute("tab", InternshipTab.of(onglet));
		model.addAttribute("base", "/admin/stages/" + id);
		model.addAttribute("teachers", directory.activeTeachers());
		return "internship";
	}

	@GetMapping("/etudiants")
	String students(Model model) {
		model.addAttribute("students", directory.students());
		return "admin/students";
	}

	@GetMapping("/enseignants")
	String teachers(Model model) {
		model.addAttribute("teachers", directory.teachers());
		return "admin/teachers";
	}

	@GetMapping("/entreprises")
	String companies(Model model) {
		model.addAttribute("companies", directory.companies());
		return "admin/companies";
	}

}
