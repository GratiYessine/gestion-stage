package tn.iit.stages.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Enforces the layer rules of docs/architecture.md. Rules may match nothing while a
 * layer is still empty, hence allowEmptyShould.
 */
class LayerRulesTests {

	private static JavaClasses application;

	@BeforeAll
	static void importApplicationClasses() {
		application = new ClassFileImporter().withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
			.importPackages("tn.iit.stages");
	}

	@Test
	void domainDependsOnNoOtherLayer() {
		check(noClasses().that()
			.resideInAPackage("..stages.domain..")
			.should()
			.dependOnClassesThat()
			.resideInAnyPackage("..stages.repository..", "..stages.service..", "..stages.dto..", "..stages.web..",
					"..stages.config.."));
	}

	@Test
	void serviceDoesNotDependOnWeb() {
		check(noClasses().that()
			.resideInAPackage("..stages.service..")
			.should()
			.dependOnClassesThat()
			.resideInAPackage("..stages.web.."));
	}

	@Test
	void webDoesNotUseRepositories() {
		check(noClasses().that()
			.resideInAPackage("..stages.web..")
			.should()
			.dependOnClassesThat()
			.resideInAPackage("..stages.repository.."));
	}

	@Test
	void webDoesNotUseEntities() {
		check(noClasses().that()
			.resideInAPackage("..stages.web..")
			.should()
			.dependOnClassesThat()
			.areAnnotatedWith("jakarta.persistence.Entity"));
	}

	@Test
	void mvcAndApiStayIndependent() {
		check(noClasses().that()
			.resideInAPackage("..stages.web.mvc..")
			.should()
			.dependOnClassesThat()
			.resideInAPackage("..stages.web.api.."));
		check(noClasses().that()
			.resideInAPackage("..stages.web.api..")
			.should()
			.dependOnClassesThat()
			.resideInAPackage("..stages.web.mvc.."));
	}

	@Test
	void controllersLiveInTheirPackage() {
		check(classes().that()
			.areAnnotatedWith("org.springframework.stereotype.Controller")
			.should()
			.resideInAPackage("..stages.web.mvc.."));
		check(classes().that()
			.areAnnotatedWith("org.springframework.web.bind.annotation.RestController")
			.should()
			.resideInAPackage("..stages.web.api.."));
	}

	private static void check(ArchRule rule) {
		rule.allowEmptyShould(true).check(application);
	}

}
