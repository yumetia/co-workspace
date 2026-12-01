package com.coworkspace.common.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

/**
 * Injecte l'identifiant de l'utilisateur connecté dans un paramètre de contrôleur :
 * {@code public UserResponse me(@CurrentUserId Long userId)}.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@AuthenticationPrincipal(expression = "T(java.lang.Long).valueOf(subject)", errorOnInvalidType = true)
public @interface CurrentUserId {
}
