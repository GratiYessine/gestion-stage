package tn.iit.stages.web.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import tn.iit.stages.DemoApplicationTest;

/**
 * Keeps docs/api.md complete: it lists every address of the API, and no other.
 */
@DemoApplicationTest
class ApiDocumentationTests {

	private static final Pattern ROW = Pattern.compile("(?m)^\\| `(GET|POST|PUT|DELETE) (/api/[^`]+)`");

	@Test
	void everyAddressIsDocumented(
			@Autowired @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping mapping)
			throws Exception {
		Set<String> addresses = mapping.getHandlerMethods()
			.keySet()
			.stream()
			.flatMap(request -> request.getPatternValues()
				.stream()
				.filter(path -> path.startsWith("/api/"))
				.flatMap(path -> request.getMethodsCondition().getMethods().stream().map(method -> method + " " + path)))
			.map(ApiDocumentationTests::withoutNames)
			.collect(Collectors.toCollection(TreeSet::new));
		// Handled by Spring Security, without a controller
		addresses.add("POST /api/session");
		addresses.add("DELETE /api/session");

		Set<String> documented = ROW.matcher(Files.readString(Path.of("../docs/api.md")))
			.results()
			.map(row -> withoutNames(row.group(1) + " " + row.group(2)))
			.collect(Collectors.toCollection(TreeSet::new));

		assertThat(documented).isEqualTo(addresses);
	}

	/**
	 * {id} and {stepId} are the same address.
	 */
	private static String withoutNames(String address) {
		return address.replaceAll("\\{\\w+}", "{}");
	}

}
