package com.coworkspace.user;

import com.coworkspace.common.exception.ConflictException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Locale;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * Membre ou administrateur de l'espace de coworking.
 * L'état du compte ne change que par les méthodes métier, qui refusent les transitions impossibles.
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "first_name", nullable = false)
    private String firstName;

    @Column(name = "last_name", nullable = false)
    private String lastName;

    private String phone;

    @Column(name = "photo_url")
    private String photoUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserStatus status;

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** Réservé à JPA. */
    protected User() {
    }

    private User(String email, String passwordHash, String firstName, String lastName, String phone) {
        this.email = normalizeEmail(email);
        this.passwordHash = passwordHash;
        this.firstName = firstName.trim();
        this.lastName = lastName.trim();
        this.phone = blankToNull(phone);
        this.role = Role.MEMBER;
        this.status = UserStatus.PENDING;
        this.emailVerified = false;
    }

    /** Crée un nouveau membre : en attente, email non vérifié. */
    public static User register(String email, String passwordHash, String firstName, String lastName, String phone) {
        return new User(email, passwordHash, firstName, lastName, phone);
    }

    /** Les emails sont comparés sans tenir compte de la casse ni des espaces autour. */
    public static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    /** Le membre a cliqué sur le lien de confirmation reçu par email. */
    public void confirmEmail() {
        if (emailVerified) {
            throw new ConflictException("Cette adresse email est déjà confirmée.");
        }
        emailVerified = true;
    }

    /** Un administrateur valide l'inscription : le compte devient actif. */
    public void approve() {
        if (status != UserStatus.PENDING) {
            throw new ConflictException("Ce compte a déjà été validé.");
        }
        if (!emailVerified) {
            throw new ConflictException("Le membre doit d'abord confirmer son adresse email.");
        }
        status = UserStatus.ACTIVE;
    }

    /** Un administrateur désactive le compte : la connexion est refusée immédiatement. */
    public void deactivate() {
        if (status != UserStatus.ACTIVE) {
            throw new ConflictException("Seul un compte actif peut être désactivé.");
        }
        status = UserStatus.INACTIVE;
    }

    /** Un administrateur réactive un compte désactivé. */
    public void reactivate() {
        if (status != UserStatus.INACTIVE) {
            throw new ConflictException("Seul un compte désactivé peut être réactivé.");
        }
        status = UserStatus.ACTIVE;
    }

    /** Modifie les informations du profil (l'email et le rôle ne sont jamais modifiables ici). */
    public void updateProfile(String firstName, String lastName, String phone) {
        this.firstName = firstName.trim();
        this.lastName = lastName.trim();
        this.phone = blankToNull(phone);
    }

    public void changePassword(String newPasswordHash) {
        this.passwordHash = newPasswordHash;
    }

    /** Remplace la photo et renvoie l'URL de l'ancienne (ou null), pour pouvoir supprimer le fichier. */
    public String replacePhoto(String newPhotoUrl) {
        String previous = photoUrl;
        photoUrl = newPhotoUrl;
        return previous;
    }

    public void promoteToAdmin() {
        role = Role.ADMIN;
    }

    public boolean isActive() {
        return status == UserStatus.ACTIVE;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getPhone() {
        return phone;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public Role getRole() {
        return role;
    }

    public UserStatus getStatus() {
        return status;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
