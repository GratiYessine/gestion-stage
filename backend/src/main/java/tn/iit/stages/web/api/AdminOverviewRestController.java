package tn.iit.stages.web.api;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.stages.dto.AdminDashboard;
import tn.iit.stages.service.AccountService;
import tn.iit.stages.service.DashboardService;

@RestController
@RequestMapping("/api/admin")
class AdminOverviewRestController {

	private final DashboardService dashboards;

	private final AccountService accounts;

	AdminOverviewRestController(DashboardService dashboards, AccountService accounts) {
		this.dashboards = dashboards;
		this.accounts = accounts;
	}

	@GetMapping("/dashboard")
	AdminDashboard dashboard() {
		return dashboards.forAdministrator();
	}

	@DeleteMapping("/password-requests/{userId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void dismissPasswordRequest(@PathVariable Long userId) {
		accounts.dismissPasswordRequest(userId);
	}

}
