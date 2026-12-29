package tn.iit.stages.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * The student and the supervisor are chosen at creation. Later, the student no longer
 * changes and the supervisor changes with a separate action.
 */
public record InternshipForm(@NotNull Long studentId, @NotNull Long companyId, Long supervisorId,
		@NotBlank @Size(max = 200) String title, @Size(max = 5000) String description, @NotNull LocalDate startDate,
		@NotNull LocalDate endDate) {

	public static InternshipForm empty() {
		return new InternshipForm(null, null, null, null, null, null, null);
	}

	@AssertTrue
	@JsonIgnore
	public boolean isEndDateAfterStartDate() {
		return startDate == null || endDate == null || endDate.isAfter(startDate);
	}

}
