package tn.iit.stages.web.api;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.stages.dto.CurrentUser;
import tn.iit.stages.dto.InternshipDetails;
import tn.iit.stages.dto.InternshipFilter;
import tn.iit.stages.dto.InternshipSummary;
import tn.iit.stages.dto.MeetingDetails;
import tn.iit.stages.dto.TeacherDashboard;
import tn.iit.stages.service.DashboardService;
import tn.iit.stages.service.DeliverableFileService;
import tn.iit.stages.service.InternshipService;
import tn.iit.stages.web.FileTransfer;

/**
 * What a teacher reads about the internships they supervise.
 */
@RestController
@RequestMapping("/api/teacher")
class TeacherRestController {

	private final DashboardService dashboards;

	private final InternshipService internships;

	private final DeliverableFileService files;

	TeacherRestController(DashboardService dashboards, InternshipService internships, DeliverableFileService files) {
		this.dashboards = dashboards;
		this.internships = internships;
		this.files = files;
	}

	@GetMapping("/dashboard")
	TeacherDashboard dashboard(@AuthenticationPrincipal CurrentUser user) {
		return dashboards.forTeacher(user.getId());
	}

	@GetMapping("/meetings")
	List<MeetingDetails> meetings(@AuthenticationPrincipal CurrentUser user) {
		return dashboards.meetingsOf(user.getId());
	}

	@GetMapping("/internships")
	List<InternshipSummary> internships(@AuthenticationPrincipal CurrentUser user) {
		return internships.search(InternshipFilter.supervisedBy(user.getId()));
	}

	@GetMapping("/internships/{id}")
	InternshipDetails internship(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user) {
		return internships.getSupervised(id, user.getId());
	}

	@GetMapping("/internships/{id}/deliverables/{deliverableId}/file")
	ResponseEntity<byte[]> downloadFile(@PathVariable Long id, @PathVariable Long deliverableId,
			@AuthenticationPrincipal CurrentUser user) {
		return FileTransfer.send(files.forSupervisor(user.getId(), id, deliverableId));
	}

}
