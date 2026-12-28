package tn.iit.stages.web.mvc;

import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tn.iit.stages.exception.BusinessRuleException;

/**
 * Common handling of submitted forms and buttons: after a success, redirect (so that
 * reloading the page does not repeat the action); after a refusal, say why.
 */
final class Forms {

	private Forms() {
	}

	/**
	 * Runs the action if the form is valid. Otherwise, or if a business rule refuses it,
	 * shows the form again with what the user typed.
	 */
	static String submit(BindingResult errors, RedirectAttributes redirect, String view, String target, String notice,
			Runnable action) {
		if (errors.hasErrors()) {
			return view;
		}
		try {
			action.run();
		}
		catch (BusinessRuleException ex) {
			errors.reject(messageKey(ex));
			return view;
		}
		redirect.addFlashAttribute("notice", notice);
		return "redirect:" + target;
	}

	/**
	 * Runs the action of a button, then returns to the target page with the result.
	 */
	static String act(RedirectAttributes redirect, String target, String notice, Runnable action) {
		try {
			action.run();
			redirect.addFlashAttribute("notice", notice);
		}
		catch (BusinessRuleException ex) {
			redirect.addFlashAttribute("problem", messageKey(ex));
		}
		return "redirect:" + target;
	}

	static String messageKey(BusinessRuleException ex) {
		return "rule." + ex.getRule();
	}

}
