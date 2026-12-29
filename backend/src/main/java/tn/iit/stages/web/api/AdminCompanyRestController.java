package tn.iit.stages.web.api;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.stages.dto.CompanyForm;
import tn.iit.stages.dto.CompanySummary;
import tn.iit.stages.service.CompanyService;
import tn.iit.stages.service.DirectoryService;

@RestController
@RequestMapping("/api/admin/companies")
class AdminCompanyRestController {

	private final DirectoryService directory;

	private final CompanyService companies;

	AdminCompanyRestController(DirectoryService directory, CompanyService companies) {
		this.directory = directory;
		this.companies = companies;
	}

	@GetMapping
	List<CompanySummary> companies() {
		return directory.companies();
	}

	@PostMapping
	ResponseEntity<Void> create(@Valid @RequestBody CompanyForm form) {
		return Created.at(companies.create(form));
	}

	@GetMapping("/{id}")
	CompanyForm company(@PathVariable Long id) {
		return companies.get(id);
	}

	@PutMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void update(@PathVariable Long id, @Valid @RequestBody CompanyForm form) {
		companies.update(id, form);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@PathVariable Long id) {
		companies.delete(id);
	}

}
