package com.coworkspace.user;

import com.coworkspace.common.exception.NotFoundException;
import com.coworkspace.user.dto.UserResponse;
import com.coworkspace.user.event.AccountApprovedEvent;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Gestion des membres par un administrateur. */
@Service
public class AdminUserService {

    private final UserRepository userRepository;
    private final ApplicationEventPublisher events;

    public AdminUserService(UserRepository userRepository, ApplicationEventPublisher events) {
        this.userRepository = userRepository;
        this.events = events;
    }

    /** Sans statut : tous les membres, du plus récent au plus ancien. Avec statut : par ordre d'inscription. */
    @Transactional(readOnly = true)
    public List<UserResponse> list(UserStatus status) {
        List<User> users = status == null
                ? userRepository.findAllByOrderByCreatedAtDesc()
                : userRepository.findAllByStatusOrderByCreatedAtAsc(status);
        return users.stream().map(UserResponse::from).toList();
    }

    @Transactional
    public UserResponse approve(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Membre introuvable."));
        user.approve();
        events.publishEvent(new AccountApprovedEvent(user.getEmail(), user.getFirstName()));
        return UserResponse.from(user);
    }
}
