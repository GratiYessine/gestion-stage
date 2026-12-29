package tn.iit.stages.service;

import static tn.iit.stages.exception.BusinessRuleException.require;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.domain.Company;
import tn.iit.stages.dto.CompanyForm;
import tn.iit.stages.exception.BusinessRule;
import tn.iit.stages.exception.ResourceNotFoundException;
import tn.iit.stages.repository.CompanyRepository;
import tn.iit.stages.repository.InternshipRepository;

@Service
@Transactional
public class CompanyService {

	private final CompanyRepository companies;

	private final InternshipRepository internships;

	CompanyService(CompanyRepository companies, InternshipRepository internships) {
		this.companies = companies;
		this.internships = internships;
	}

	@Transactional(readOnly = true)
	public CompanyForm get(Long id) {
		Company company = find(id);
		return new CompanyForm(company.getName(), company.getSector(), company.getAddress(), company.getContactName(),
				company.getContactEmail(), company.getContactPhone());
	}

	/**
	 * Returns the identifier of the new record.
	 */
	public Long create(CompanyForm form) {
		return companies.save(new Company(form.name(), form.sector(), form.address(), form.contactName(),
				form.contactEmail(), form.contactPhone())).getId();
	}

	public void update(Long id, CompanyForm form) {
		find(id).update(form.name(), form.sector(), form.address(), form.contactName(), form.contactEmail(),
				form.contactPhone());
	}

	@Transactional(readOnly = true)
	public boolean canDelete(Long id) {
		return !internships.existsByCompanyId(id);
	}

	public void delete(Long id) {
		Company company = find(id);
		require(canDelete(id), BusinessRule.COMPANY_LINKED);
		companies.delete(company);
	}

	private Company find(Long id) {
		return companies.findById(id).orElseThrow(() -> new ResourceNotFoundException("Company " + id));
	}

}
