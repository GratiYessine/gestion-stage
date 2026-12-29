package tn.iit.stages.web.api;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Requests under /api refused before a controller is chosen: unknown address, or a file that
 * is too large. {@link ApiAdvice} only receives the errors of the controllers.
 */
@RestControllerAdvice
class UnknownAddressAdvice {

	private final ApiAdvice errors;

	UnknownAddressAdvice(ApiAdvice errors) {
		this.errors = errors;
	}

	/**
	 * Throwing the same exception again leaves it to the pages.
	 */
	@ExceptionHandler({ NoResourceFoundException.class, HttpRequestMethodNotSupportedException.class,
			HttpMediaTypeNotSupportedException.class, HttpMediaTypeNotAcceptableException.class,
			MultipartException.class })
	ResponseEntity<Object> notAccepted(Exception ex, HttpServletRequest request, WebRequest webRequest)
			throws Exception {
		if (!request.getRequestURI().startsWith(request.getContextPath() + "/api/")) {
			throw ex;
		}
		if (ex instanceof MultipartException && !(ex instanceof MaxUploadSizeExceededException)) {
			return errors.unreadable();
		}
		return errors.handleException(ex, webRequest);
	}

}
