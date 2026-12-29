package tn.iit.stages.dto;

import java.util.List;

public record AdminDashboard(long inProgress, long planned, long unsupervised, long lateSteps, long total,
		List<LabelCount> byStatus, List<LabelCount> byProgram, List<AttentionItem> attention,
		List<InternshipSummary> current, List<PasswordRequest> passwordRequests) {
}
