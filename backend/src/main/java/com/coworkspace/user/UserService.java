package com.coworkspace.user;

import com.coworkspace.common.exception.BusinessException;
import com.coworkspace.common.exception.NotFoundException;
import com.coworkspace.user.dto.ChangePasswordRequest;
import com.coworkspace.user.dto.UpdateProfileRequest;
import com.coworkspace.user.dto.UserResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

/** Profil de l'utilisateur connecté. */
@Service
public class UserService {

    static final String WRONG_CURRENT_PASSWORD = "Le mot de passe actuel est incorrect.";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final PhotoStorageService photoStorage;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       PhotoStorageService photoStorage) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.photoStorage = photoStorage;
    }

    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = find(userId);
        user.updateProfile(request.firstName(), request.lastName(), request.phone());
        return UserResponse.from(user);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = find(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BusinessException(WRONG_CURRENT_PASSWORD);
        }
        user.changePassword(passwordEncoder.encode(request.newPassword()));
    }

    @Transactional
    public UserResponse updatePhoto(Long userId, MultipartFile file) {
        User user = find(userId);
        String newPhotoUrl = photoStorage.store(file);
        String previousPhotoUrl = user.replacePhoto(newPhotoUrl);
        cleanUpFilesAfterTransaction(previousPhotoUrl, newPhotoUrl);
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse deletePhoto(Long userId) {
        User user = find(userId);
        String previousPhotoUrl = user.replacePhoto(null);
        cleanUpFilesAfterTransaction(previousPhotoUrl, null);
        return UserResponse.from(user);
    }

    /**
     * Les fichiers ne sont supprimés qu'une fois la base à jour :
     * l'ancien si l'enregistrement réussit, le nouveau s'il échoue. On n'a jamais de profil qui pointe vers un fichier absent.
     */
    private void cleanUpFilesAfterTransaction(String previousPhotoUrl, String newPhotoUrl) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                photoStorage.delete(status == STATUS_COMMITTED ? previousPhotoUrl : newPhotoUrl);
            }
        });
    }

    private User find(Long userId) {
        return userRepository.findById(userId).orElseThrow(() -> new NotFoundException("Utilisateur introuvable."));
    }
}
