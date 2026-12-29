package tn.iit.stages.web.api;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.context.MessageSource;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tn.iit.stages.exception.BusinessRuleException;
import tn.iit.stages.exception.ResourceNotFoundException;
import tools.jackson.databind.exc.MismatchedInputException;

/**
 * Errors of the REST controllers, in the "problem details" format (RFC 9457): "detail" is
 * a French sentence for the person, "code" is a stable name for the program.
 */
@RestControllerAdvice(basePackageClasses = ApiAdvice.class)
class ApiAdvice extends ResponseEntityExceptionHandler {

	private static final String CODE = "code";

	private final MessageSource messages;

	/** The request being answered: Spring injects a proxy. */
	private final HttpServletRequest currentRequest;

	ApiAdvice(MessageSource messages, HttpServletRequest currentRequest) {
		this.messages = messages;
		this.currentRequest = currentRequest;
	}

	/**
	 * Removes spaces around the search criteria, as in the pages. {@link TextDeserializer}
	 * does it for the JSON bodies.
	 */
	@InitBinder
	void trimText(WebDataBinder binder) {
		binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
	}

	@ExceptionHandler(ResourceNotFoundException.class)
	ResponseEntity<Object> notFound() {
		return respond(problem(HttpStatus.NOT_FOUND, "NOT_FOUND", "api.NOT_FOUND"));
	}

	@ExceptionHandler(BusinessRuleException.class)
	ResponseEntity<Object> refused(BusinessRuleException ex) {
		return respond(problem(HttpStatus.CONFLICT, ex.getRule().name(), "rule." + ex.getRule()));
	}

	/**
	 * Two people saved at the same moment and the database refused the second one.
	 */
	@ExceptionHandler(DataIntegrityViolationException.class)
	ResponseEntity<Object> concurrentChange() {
		return respond(problem(HttpStatus.CONFLICT, "CONCURRENT_CHANGE", "error.concurrent"));
	}

	/**
	 * The cause goes to the log, never to the client.
	 */
	@ExceptionHandler(Exception.class)
	ResponseEntity<Object> unexpected(Exception ex) {
		logger.error("Unexpected error in the API", ex);
		return respond(problem(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "api.INTERNAL_ERROR"));
	}

	/**
	 * A file was expected, but the request is not a form that can be read.
	 */
	@ExceptionHandler(MultipartException.class)
	ResponseEntity<Object> unreadable() {
		return respond(problem(HttpStatus.BAD_REQUEST, "BAD_REQUEST",
				"problemDetail." + HttpMessageNotReadableException.class.getName()));
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		return invalidFields(ex.getFieldErrors()
			.stream()
			.collect(Collectors.groupingBy(FieldError::getField, TreeMap::new,
					Collectors.mapping(this::text, Collectors.toList()))));
	}

	/**
	 * A value of the wrong type is reported on its field, for example a date that does not
	 * exist. Anything else means that the body is not the expected JSON.
	 */
	@Override
	protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		if (ex.getCause() instanceof MismatchedInputException mismatch && !mismatch.getPath().isEmpty()) {
			String type = mismatch.getTargetType() == null ? "" : mismatch.getTargetType().getName();
			MessageSourceResolvable reason = new DefaultMessageSourceResolvable(
					new String[] { "typeMismatch." + type, "typeMismatch" });
			return invalidFields(Map.of(mismatch.getPath().getLast().getPropertyName(), List.of(text(reason))));
		}
		return super.handleHttpMessageNotReadable(ex, headers, status, request);
	}

	/**
	 * Gives the errors detected by Spring the same format as the others.
	 */
	@Override
	protected ResponseEntity<Object> createResponseEntity(Object body, HttpHeaders headers, HttpStatusCode status,
			WebRequest request) {
		if (body instanceof ProblemDetail problem
				&& (problem.getProperties() == null || !problem.getProperties().containsKey(CODE))) {
			problem.setProperty(CODE, HttpStatus.valueOf(status.value()).name());
			problem.setInstance(address());
		}
		return ResponseEntity.status(status)
			.headers(headers)
			.contentType(MediaType.APPLICATION_PROBLEM_JSON)
			.body(body);
	}

	private ResponseEntity<Object> invalidFields(Map<String, List<String>> reasons) {
		ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "INVALID_FIELDS", "api.INVALID_FIELDS");
		problem.setProperty("fields", reasons);
		return respond(problem);
	}

	private ProblemDetail problem(HttpStatus status, String code, String message) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status,
				messages.getMessage(message, null, LocaleContextHolder.getLocale()));
		problem.setProperty(CODE, code);
		problem.setInstance(address());
		return problem;
	}

	private URI address() {
		return URI.create(currentRequest.getRequestURI());
	}

	private String text(MessageSourceResolvable reason) {
		return messages.getMessage(reason, LocaleContextHolder.getLocale());
	}

	private static ResponseEntity<Object> respond(ProblemDetail problem) {
		return ResponseEntity.status(problem.getStatus())
			.contentType(MediaType.APPLICATION_PROBLEM_JSON)
			.body(problem);
	}

}
