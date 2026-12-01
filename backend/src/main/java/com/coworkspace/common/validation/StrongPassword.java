package com.coworkspace.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Règles d'un nouveau mot de passe, communes à l'inscription, à la réinitialisation et au changement :
 * 8 à 72 caractères (72 = limite de BCrypt, au-delà le reste serait ignoré), au moins une lettre et un chiffre.
 */
@NotBlank(message = "Le mot de passe est obligatoire.")
@Size(min = 8, max = 72, message = "Le mot de passe doit contenir entre 8 et 72 caractères.")
@Pattern(regexp = "^(?=.*\\p{L})(?=.*\\d).*$", message = "Le mot de passe doit contenir au moins une lettre et un chiffre.")
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = {})
@Documented
public @interface StrongPassword {

    String message() default "Le mot de passe n'est pas valide.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
