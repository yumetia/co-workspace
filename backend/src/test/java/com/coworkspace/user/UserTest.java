package com.coworkspace.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.coworkspace.common.exception.ConflictException;
import org.junit.jupiter.api.Test;

class UserTest {

    private static User newMember() {
        return User.register("  Alice@Example.COM ", "hash", " Alice ", "Martin", "  ");
    }

    @Test
    void approvalRequiresConfirmedEmail() {
        User user = newMember();

        assertThatThrownBy(user::approve)
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("confirmer son adresse email");
    }

    @Test
    void impossibleTransitionsAreRejected() {
        User user = newMember();
        user.confirmEmail();

        assertThatThrownBy(user::confirmEmail).isInstanceOf(ConflictException.class);
        assertThatThrownBy(user::deactivate).isInstanceOf(ConflictException.class);
        assertThatThrownBy(user::reactivate).isInstanceOf(ConflictException.class);

        user.approve();
        assertThatThrownBy(user::approve).isInstanceOf(ConflictException.class);
    }
}
