package tn.iit.stages.web.mvc;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import tn.iit.stages.dto.CurrentUser;
import tn.iit.stages.dto.InternshipFilter;
import tn.iit.stages.service.DashboardService;
import tn.iit.stages.service.DeliverableFileService;
import tn.iit.stages.service.InternshipService;
import tn.iit.stages.web.FileTransfer;

@Controller
@RequestMapping("/enseignant")
class TeacherController extends TeacherPages {

	private final DashboardService dashboards;

	private final InternshipService internships;

	private final DeliverableFileService files;

	TeacherController(DashboardService dashboards, InternshipService internships, DeliverableFileService files) {
		this.dashboards = dashboards;
		this.internships = internships;
		this.files = files;
	}

	@GetMapping
	String dashboard(@AuthenticationPrincipal CurrentUser user, Model model) {
		model.addAttribute("dashboard", dashboards.forTeacher(user.getId()));
		return "teacher/dashboard";
	}

	@GetMapping("/etudiants")
	String students(@AuthenticationPrincipal CurrentUser user, Model model) {
		model.addAttribute("internships", internships.search(InternshipFilter.supervisedBy(user.getId())));
		return "teacher/students";
	}

	@GetMapping("/reunions")
	String meetings(@AuthenticationPrincipal CurrentUser user, Model model) {
		model.addAttribute("meetings", dashboards.meetingsOf(user.getId()));
		return "teacher/meetings";
	}

	@GetMapping("/stages/{id}")
	String internship(@PathVariable Long id, @RequestParam(defaultValue = "etapes") String onglet,
			@AuthenticationPrincipal CurrentUser user, Model model) {
		model.addAttribute("internship", internships.getSupervised(id, user.getId()));
		model.addAttribute("tab", InternshipTab.of(onglet));
		model.addAttribute("base", "/enseignant/stages/" + id);
		return "internship";
	}

	@GetMapping("/stages/{id}/livrables/{deliverableId}/fichier")
	ResponseEntity<byte[]> downloadFile(@PathVariable Long id, @PathVariable Long deliverableId,
			@AuthenticationPrincipal CurrentUser user) {
		return FileTransfer.send(files.forSupervisor(user.getId(), id, deliverableId));
	}

}
