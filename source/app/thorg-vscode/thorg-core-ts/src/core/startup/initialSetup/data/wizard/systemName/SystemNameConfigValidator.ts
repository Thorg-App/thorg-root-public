import { SYSTEM_NAME_CONFIG_CONSTANTS, SystemNameType } from './SYSTEM_NAME_CONFIG_CONSTANTS';
import { ValidationResult } from '../base/ValidationResult';

export class SystemNameConfigValidator {
  /**
   * OK note this implementation is NOT perfect and is NOT ready to FLEX with truly different
   * regexes that are passed in. However, the use case for this is scoped down to just system
   * names, and these are unlikely to change. We moved out the regex settings to make sure the
   * regexes within the package.json are aligned. Anyhow given that the use case is very scoped
   * down don't want to over-engineer this into
   * [FizzBuzz Enterprise Edition](https://github.com/EnterpriseQualityCoding/FizzBuzzEnterpriseEdition). */
  static checkIfValid(type: SystemNameType, value: string | undefined): ValidationResult {
    const config = SYSTEM_NAME_CONFIG_CONSTANTS[type];

    const VALID_NAME_REGEX_EXP = new RegExp(config.pattern);

    if (!value) {
      return { isValid: false, message: `${type} is required` };
    }
    if (value.length < config.minLength) {
      return { isValid: false, message: `${type} must be at least ${config.minLength} characters` };
    }

    if (value.length > config.maxLength) {
      return { isValid: false, message: `${type} must be at most ${config.maxLength} characters` };
    }

    if (!VALID_NAME_REGEX_EXP.test(value)) {
      // Spaces are special as they are a bit harder to see in the input/and in
      // validation messaging. Hence, we will add special message to make it clear.
      var msgOptionalPrefix = '';
      if (value.includes(' ')) {
        msgOptionalPrefix = `${type} cannot contain spaces. `;
      }

      if (!/^[a-z]/.test(value)) {
        return { isValid: false, message: `${type} must start with a lowercase letter` };
      }

      const inverseRegex = new RegExp(`[^${config.allowedChars}]`, 'g');
      const nonMatchingChars = value.match(inverseRegex);

      return {
        isValid: false,
        message: `${msgOptionalPrefix}${type} can only contain lowercase letters, numbers, hyphens, and underscores. Not-allowed characters: [${[...new Set(nonMatchingChars)].join(', ')}]`,
      };
    }
    return { isValid: true };
  }
}
