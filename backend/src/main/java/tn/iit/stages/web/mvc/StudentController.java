package tn.iit.stages.web.mvc;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tn.iit.stages.dto.CurrentUser;
import tn.iit.stages.dto.DeliverableForm;
import tn.iit.stages.dto.FileUpload;
import tn.iit.stages.dto.ProgressForm;
import tn.iit.stages.service.DeliverableFileService;
import tn.iit.stages.service.InternshipService;
import tn.iit.stages.service.StudentWorkService;
import tn.iit.stages.web.FileTransfer;

@Controller
@RequestMapping("/etudiant")
class StudentController {

	private static final String HOME = "/etudiant";

	private static final String DELIVERABLES = "/etudiant?onglet=livrables";

	private static final String PROGRESS_FORM = "student/progress-form";

	private static final String DELIVERABLE_FORM = "student/deliverable-form";

	private final InternshipService internships;

	private final StudentWorkService work;

	private final DeliverableFileService files;

	StudentController(InternshipService internships, StudentWorkService work, DeliverableFileService files) {
		this.internships = internships;
		this.work = work;
		this.files = files;
	}

	@ModelAttribute("space")
	String space() {
		return "student";
	}

	@ModelAttribute("maxFileSize")
	int maxFileSize() {
		return FileUpload.MAX_SIZE;
	}

	@ModelAttribute("user")
	CurrentUser user(@AuthenticationPrincipal CurrentUser user) {
		return user;
	}

	@GetMapping
	String internship(@RequestParam(defaultValue = "etapes") String onglet, @AuthenticationPrincipal CurrentUser user,
			Model model) {
		return internships.findForStudent(user.getId()).map(internship -> {
			model.addAttribute("internship", internship);
			model.addAttribute("tab", InternshipTab.of(onglet));
			model.addAttribute("base", HOME);
			return "internship";
		}).orElse("student/no-internship");
	}

	@GetMapping("/etapes/{id}")
	String declareProgress(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user, Model model) {
		model.addAttribute("form", work.progress(user.getId(), id));
		return progressPage(id, user, model);
	}

	@PostMapping("/etapes/{id}")
	String declareProgress(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user,
			@Valid @ModelAttribute("form") ProgressForm form, BindingResult errors, Model model,
			RedirectAttributes redirect) {
		return Forms.submit(errors, redirect, progressPage(id, user, model), HOME, "progress.declared",
				() -> work.declareProgress(user.getId(), id, form));
	}

	@GetMapping("/livrables/nouveau")
	String submitDeliverable(Model model) {
		model.addAttribute("form", DeliverableForm.empty());
		return DELIVERABLE_FORM;
	}

	@PostMapping("/livrables/nouveau")
	String submitDeliverable(@AuthenticationPrincipal CurrentUser user,
			@Valid @ModelAttribute("form") DeliverableForm form, BindingResult errors,
			@RequestParam(required = false) MultipartFile file, Model model, RedirectAttributes redirect) {
		FileUpload upload = receive(file, model);
		return Forms.submit(errors, redirect, DELIVERABLE_FORM, DELIVERABLES, "deliverable.created",
				() -> work.submitDeliverable(user.getId(), form, upload));
	}

	@GetMapping("/livrables/{id}")
	String editDeliverable(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user, Model model) {
		model.addAttribute("form", work.deliverable(user.getId(), id));
		return deliverablePage(id, user, model);
	}

	@PostMapping("/livrables/{id}")
	String editDeliverable(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user,
			@Valid @ModelAttribute("form") DeliverableForm form, BindingResult errors,
			@RequestParam(required = false) MultipartFile file,
			@RequestParam(defaultValue = "false") boolean removeFile, Model model, RedirectAttributes redirect) {
		FileUpload upload = receive(file, model);
		return Forms.submit(errors, redirect, deliverablePage(id, user, model), DELIVERABLES, "deliverable.updated",
				() -> work.updateDeliverable(user.getId(), id, form, upload, removeFile));
	}

	@GetMapping("/livrables/{id}/fichier")
	ResponseEntity<byte[]> downloadFile(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user) {
		return FileTransfer.send(files.forStudent(user.getId(), id));
	}

	/**
	 * A browser never keeps a chosen file when a form is shown again: the page says so.
	 */
	private static FileUpload receive(MultipartFile file, Model model) {
		FileUpload upload = FileTransfer.receive(file);
		model.addAttribute("fileToChooseAgain", upload != null);
		return upload;
	}

	private String progressPage(Long id, CurrentUser user, Model model) {
		model.addAttribute("id", id);
		model.addAttribute("stepTitle", work.stepTitle(user.getId(), id));
		return PROGRESS_FORM;
	}

	private String deliverablePage(Long id, CurrentUser user, Model model) {
		model.addAttribute("id", id);
		model.addAttribute("currentFile", work.deliverableFile(user.getId(), id));
		return DELIVERABLE_FORM;
	}

}
