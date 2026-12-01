package com.coworkspace.user;

import com.coworkspace.common.security.CurrentUserId;
import com.coworkspace.user.dto.ChangePasswordRequest;
import com.coworkspace.user.dto.UpdateProfileRequest;
import com.coworkspace.user.dto.UserResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Profil de l'utilisateur connecté : chacun ne peut modifier que le sien. */
@RestController
@RequestMapping("/api/users/me")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PutMapping
    public UserResponse updateProfile(@CurrentUserId Long userId, @Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateProfile(userId, request);
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@CurrentUserId Long userId, @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(userId, request);
    }

    @PostMapping(path = "/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UserResponse updatePhoto(@CurrentUserId Long userId, @RequestParam("file") MultipartFile file) {
        return userService.updatePhoto(userId, file);
    }

    @DeleteMapping("/photo")
    public UserResponse deletePhoto(@CurrentUserId Long userId) {
        return userService.deletePhoto(userId);
    }
}
