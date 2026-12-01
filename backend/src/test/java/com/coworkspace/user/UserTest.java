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
    void registerCreatesPendingMemberWithNormalizedData() {
        User user = newMember();

        assertThat(user.getEmail()).isEqualTo("alice@example.com");
        assertThat(user.getFirstName()).isEqualTo("Alice");
        assertThat(user.getPhone()).isNull();
        assertThat(user.getRole()).isEqualTo(Role.MEMBER);
        assertThat(user.getStatus()).isEqualTo(UserStatus.PENDING);
        assertThat(user.isEmailVerified()).isFalse();
        assertThat(user.isActive()).isFalse();
    }

    @Test
    void approvalRequiresConfirmedEmail() {
        User user = newMember();

        assertThatThrownBy(user::approve)
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("confirmer son adresse email");
    }

    @Test
    void fullLifecycleConfirmApproveDeactivateReactivate() {
        User user = newMember();

        user.confirmEmail();
        user.approve();
        assertThat(user.isActive()).isTrue();

        user.deactivate();
        assertThat(user.getStatus()).isEqualTo(UserStatus.INACTIVE);

        user.reactivate();
        assertThat(user.isActive()).isTrue();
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
