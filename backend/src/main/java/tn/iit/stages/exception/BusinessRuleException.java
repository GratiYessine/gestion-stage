package tn.iit.stages.exception;

/**
 * An action is refused because it would break a business rule.
 */
public class BusinessRuleException extends RuntimeException {

	private final BusinessRule rule;

	public BusinessRuleException(BusinessRule rule) {
		super(rule.name());
		this.rule = rule;
	}

	public BusinessRule getRule() {
		return rule;
	}

	/**
	 * Refuses the action unless the condition holds.
	 */
	public static void require(boolean condition, BusinessRule rule) {
		if (!condition) {
			throw new BusinessRuleException(rule);
		}
	}

}
