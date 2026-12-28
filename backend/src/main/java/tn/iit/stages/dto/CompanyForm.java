package tn.iit.stages.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CompanyForm(@NotBlank @Size(max = 150) String name, @Size(max = 100) String sector,
		@Size(max = 255) String address, @Size(max = 150) String contactName,
		@Email @Size(max = 254) String contactEmail, @Size(max = 30) String contactPhone) {

	public static CompanyForm empty() {
		return new CompanyForm(null, null, null, null, null, null);
	}

}
