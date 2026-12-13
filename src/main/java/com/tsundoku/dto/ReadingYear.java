package com.tsundoku.dto;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.time.Year;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

/** Ano plausível para uma leitura. O limite de baixo pega "26" digitado no lugar de "2026". Nulo é aceito. */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ReadingYear.Validator.class)
public @interface ReadingYear {

	String message() default "Informe um ano entre 1900 e o atual";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};

	class Validator implements ConstraintValidator<ReadingYear, Year> {

		private static final Year FIRST = Year.of(1900);

		@Override
		public boolean isValid(Year year, ConstraintValidatorContext context) {
			return year == null || !year.isBefore(FIRST) && !year.isAfter(Year.now());
		}

	}

}
