package com.coworkspace.user.event;

/** Un administrateur a validé l'inscription : le membre peut se connecter. */
public record AccountApprovedEvent(String email, String firstName) {
}
