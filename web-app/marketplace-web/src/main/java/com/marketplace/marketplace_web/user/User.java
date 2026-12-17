package com.marketplace.marketplace_web.user;

import jakarta.persistence.*;

@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", length = 80)
    private String name;

    @Column(name = "student_id", unique = true, length = 50)
    private String studentId;

    @Column(unique = true, length = 254)
    private String email;

    // পুরোনো app-এ এই column-এ password hash রাখা হয়।
    @Column(name = "password", length = 512)
    private String password;

    private String role;

    @Column(name = "is_disabled")
    private boolean disabled;

    @Column(name = "student_verified", nullable = false)
    private boolean studentVerified;

    private String phone;
    private String campus;
    private String department;

    @Column(name = "study_year")
    private String studyYear;

    private String location;
    private String bio;

    @Column(name = "profile_image")
    private String profileImage;

    @Column(name = "show_online_status")
    private boolean showOnlineStatus = true;

    @Column(name = "profile_visibility") private String profileVisibility = "PUBLIC";
    @Column(name = "search_visible") private boolean searchVisible = true;
    @Column(name = "show_campus_public") private boolean showCampusPublic;

    @Column(name = "password_recovery_hash", length = 512)
    private String passwordRecoveryHash;

    @Column(name = "recovery_failed_attempts")
    private int recoveryFailedAttempts;

    @Column(name = "recovery_locked_until")
    private long recoveryLockedUntil;

    @Column(name = "email_reset_code_hash", length = 512)
    private String emailResetCodeHash;

    @Column(name = "email_reset_expires_at")
    private long emailResetExpiresAt;

    @Column(name = "email_reset_failed_attempts")
    private int emailResetFailedAttempts;

    @Column(name = "email_reset_locked_until")
    private long emailResetLockedUntil;

    @Column(name = "email_reset_last_sent")
    private long emailResetLastSent;

    @Column(name = "email_reset_send_window_start")
    private long emailResetSendWindowStart;

    @Column(name = "email_reset_send_count")
    private int emailResetSendCount;

    public User() {}

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public boolean isDisabled() { return disabled; }
    public void setDisabled(boolean disabled) { this.disabled = disabled; }
    public boolean isStudentVerified() { return studentVerified; }
    public void setStudentVerified(boolean studentVerified) { this.studentVerified = studentVerified; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getCampus() { return campus; }
    public void setCampus(String campus) { this.campus = campus; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getStudyYear() { return studyYear; }
    public void setStudyYear(String studyYear) { this.studyYear = studyYear; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public String getProfileImage() { return profileImage; }
    public void setProfileImage(String profileImage) { this.profileImage = profileImage; }
    public boolean isShowOnlineStatus() { return showOnlineStatus; }
    public String getProfileVisibility() { return profileVisibility; }
    public boolean isSearchVisible() { return searchVisible; }
    public boolean isShowCampusPublic() { return showCampusPublic; }
    public void setShowOnlineStatus(boolean showOnlineStatus) { this.showOnlineStatus = showOnlineStatus; }
    public String getPasswordRecoveryHash() { return passwordRecoveryHash; }
    public void setPasswordRecoveryHash(String value) { this.passwordRecoveryHash = value; }
    public int getRecoveryFailedAttempts() { return recoveryFailedAttempts; }
    public void setRecoveryFailedAttempts(int value) { this.recoveryFailedAttempts = value; }
    public long getRecoveryLockedUntil() { return recoveryLockedUntil; }
    public void setRecoveryLockedUntil(long value) { this.recoveryLockedUntil = value; }
    public String getEmailResetCodeHash() { return emailResetCodeHash; }
    public void setEmailResetCodeHash(String value) { this.emailResetCodeHash = value; }
    public long getEmailResetExpiresAt() { return emailResetExpiresAt; }
    public void setEmailResetExpiresAt(long value) { this.emailResetExpiresAt = value; }
    public int getEmailResetFailedAttempts() { return emailResetFailedAttempts; }
    public void setEmailResetFailedAttempts(int value) { this.emailResetFailedAttempts = value; }
    public long getEmailResetLockedUntil() { return emailResetLockedUntil; }
    public void setEmailResetLockedUntil(long value) { this.emailResetLockedUntil = value; }
    public long getEmailResetLastSent() { return emailResetLastSent; }
    public void setEmailResetLastSent(long value) { this.emailResetLastSent = value; }
    public long getEmailResetSendWindowStart() { return emailResetSendWindowStart; }
    public void setEmailResetSendWindowStart(long value) { this.emailResetSendWindowStart = value; }
    public int getEmailResetSendCount() { return emailResetSendCount; }
    public void setEmailResetSendCount(int value) { this.emailResetSendCount = value; }
}
