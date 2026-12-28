package tn.iit.stages.web.mvc;

import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ResponseStatus;
import tn.iit.stages.exception.BusinessRuleException;
import tn.iit.stages.exception.ResourceNotFoundException;

/**
 * Behaviour shared by all the pages: cleaning of the text typed in forms, and the error
 * page for business exceptions.
 */
@ControllerAdvice(basePackageClasses = HomeController.class)
class MvcAdvice {

	/**
	 * Removes spaces around the text; an empty field becomes null.
	 */
	@InitBinder
	void trimText(WebDataBinder binder) {
		binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
	}

	@ExceptionHandler(ResourceNotFoundException.class)
	@ResponseStatus(HttpStatus.NOT_FOUND)
	String notFound(Model model) {
		model.addAttribute("status", HttpStatus.NOT_FOUND.value());
		return "error";
	}

	/**
	 * A page was opened for an action that is no longer possible.
	 */
	@ExceptionHandler(BusinessRuleException.class)
	@ResponseStatus(HttpStatus.CONFLICT)
	String refused(BusinessRuleException ex, Model model) {
		return conflict(Forms.messageKey(ex), model);
	}

	/**
	 * Two people saved at the same moment and the database refused the second one.
	 */
	@ExceptionHandler(DataIntegrityViolationException.class)
	@ResponseStatus(HttpStatus.CONFLICT)
	String concurrentChange(Model model) {
		return conflict("error.concurrent", model);
	}

	private static String conflict(String reason, Model model) {
		model.addAttribute("status", HttpStatus.CONFLICT.value());
		model.addAttribute("reason", reason);
		return "error";
	}

}
