package com.admin.adminpanel.controller;

import com.admin.adminpanel.model.Status;
import com.admin.adminpanel.model.User;
import com.admin.adminpanel.security.JwtUtil;
import com.admin.adminpanel.service.UserService;
import com.admin.adminpanel.service.EmailService;
import com.admin.adminpanel.util.Utils;
import com.admin.adminpanel.service.ActivityLogService;
import com.admin.adminpanel.service.NotificationService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = {"http://localhost:5500", "http://localhost:63342"})
public class AuthController {
    @GetMapping("/test-setup")
    public String testSetup() {
        return "Setup API Working";
    }


    private final UserService userService;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder encoder;
    private final EmailService emailService;
    private final ActivityLogService activityLogService;
    private final NotificationService notificationService;

    // ✅ CONSTRUCTOR (OUTSIDE METHODS)
    public AuthController(
            UserService userService,
            JwtUtil jwtUtil,
            PasswordEncoder encoder,
            EmailService emailService,
            ActivityLogService activityLogService,
            NotificationService notificationService
    ) {
        this.userService = userService;
        this.jwtUtil = jwtUtil;
        this.encoder = encoder;
        this.emailService = emailService;
        this.activityLogService = activityLogService;
        this.notificationService = notificationService;
    }

    // ✅ METHOD
    private User getLoggedInUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || !auth.isAuthenticated() || auth.getName().equals("anonymousUser")) {
            return null;
        }

        String email = auth.getName();
        return userService.findByEmail(email);
    }

    @PutMapping("/change-password")
    public Map<String, Object> changePassword(@RequestBody Map<String, String> req) {

        User loggedUser = getLoggedInUser();

        if (loggedUser == null) {
            return Map.of("success", false, "message", "User not logged in ❌");
        }

        String oldPassword = req.get("oldPassword");
        String newPassword = req.get("newPassword");

        // ✅ NULL CHECK (IMPORTANT)
        if (oldPassword == null || newPassword == null) {
            return Map.of("success", false, "message", "All fields are required ❌");
        }

        oldPassword = oldPassword.trim();
        newPassword = newPassword.trim();

        // ✅ EMPTY CHECK
        if (oldPassword.isEmpty() || newPassword.isEmpty()) {
            return Map.of("success", false, "message", "Password cannot be empty ❌");
        }

        // ❌ OLD PASSWORD CHECK
        if (!encoder.matches(oldPassword, loggedUser.getPassword())) {
            return Map.of("success", false, "message", "Old password incorrect ❌");
        }

        // ❌ SAME PASSWORD CHECK (optional but recommended)
        if (encoder.matches(newPassword, loggedUser.getPassword())) {
            return Map.of("success", false, "message", "New password cannot be same as old ❌");
        }

        // ✅ UPDATE PASSWORD
        loggedUser.setPassword(encoder.encode(newPassword));
        userService.save(loggedUser);
        activityLogService.addLog(loggedUser.getEmail(), "Password changed");
        return Map.of("success", true, "message", "Password updated successfully ✅");
    }
    // ================= VERIFY OTP =================
    @PostMapping("/verify-admin-otp")
    public Map<String, Object> verifyAdminOtp(@RequestBody Map<String, String> req) {

        String email = req.get("email");
        String otp = req.get("otp");

        if (email == null || otp == null) {
            return Map.of("success", false, "message", "Email and OTP required");
        }

        boolean valid = userService.verifyOtp(email.trim().toLowerCase(), otp.trim());

        return valid
                ? Map.of("success", true, "message", "OTP verified")
                : Map.of("success", false, "message", "Invalid or expired OTP");
    }

    // ================= USERS =================
    @GetMapping("/users")
    public Map<String, Object> getAllUsers() {
        return Map.of(
                "success", true,
                "users", userService.getAllUsers()
        );
    }

    // ================= DASHBOARD =================
    @GetMapping("/dashboard-stats")
    public Map<String, Object> getDashboardStats() {

        long totalUsers = userService.countUsers();
        long activeUsers = userService.countActiveUsers();

        return Map.of(
                "success", true,
                "totalUsers", totalUsers,
                "activeUsers", activeUsers
        );
    }
    @GetMapping("/permissions/{id}")
    public Map<String, Object> getPermissions(@PathVariable Long id){

        User user = userService.findById(id);

        if(user == null){
            return Map.of("success", false);
        }

        return Map.of(
                "addUser", user.isAddUser(),
                "deleteUser", user.isDeleteUser(),
                "updateUser", user.isUpdateUser(),
                "chat", user.isChat(),
                "logs", user.isLogs()
        );
    }
    @GetMapping("/notifications")
    public Map<String, Object> getNotifications() {

        User user = getLoggedInUser();

        if (user == null) {
            return Map.of("success", false);
        }

        return Map.of(
                "success", true,
                "notifications", notificationService.getUserNotifications(user.getEmail())
        );
    }
    @PutMapping("/notifications/mark-all-seen")
    public ResponseEntity<?> markAllSeen() {

        User user = getLoggedInUser();

        if (user == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("success", false));
        }

        notificationService.markAllSeen(user.getEmail());

        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "All marked seen"
        ));
    }
    // ================= ADD USER =================
    @PostMapping("/add-user")
    public Map<String, Object> addUser(@RequestBody User user) {

        User loggedUser = getLoggedInUser();

        if(loggedUser == null || !loggedUser.isAddUser()){
            return Map.of("success", false, "message", "Permission denied ❌");
        }

        // existing code
        String rawPassword = Utils.generatePassword();
        user.setPassword(encoder.encode(rawPassword));

        User saved = userService.register(user);
        activityLogService.addLog(loggedUser.getEmail(), "Added user: " + saved.getUsername());

        String token = userService.createPasswordResetToken(saved);

        String link = "http://localhost:5500/reset.html?token=" + token;

        emailService.sendRegistrationEmail(
                saved.getEmail(),
                saved.getUsername(),
                rawPassword,
                link
        );

        return Map.of("success", true, "message", "User created");
    }

    private void sendWelcomeEmail(User user, String rawPassword) {
        String token = userService.createPasswordResetToken(user);
        String link = "http://localhost:5500/reset.html?token=" + token;

        emailService.sendRegistrationEmail(
                user.getEmail(),
                user.getUsername(),
                rawPassword,
                link
        );
    }


    @GetMapping("/me")
    public User getCurrentUser() {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth.getName();

        User user = userService.findByEmail(email);

        if(user != null){
            user.setPassword(null);
        }

        return user;
    }
    @DeleteMapping("/activity-logs/{id}")
    public ResponseEntity<?> deleteLog(@PathVariable Long id) {

        boolean deleted = activityLogService.deleteLog(id);

        if (deleted) {
            return ResponseEntity.ok(Map.of("success", true, "message", "Deleted successfully"));
        }

        return ResponseEntity.status(404)
                .body(Map.of("success", false, "message", "Log not found"));
    }
    // ================= DELETE USER =================
    @DeleteMapping("/delete-user/{id}")
    public Map<String, Object> deleteUser(@PathVariable Long id) {

        User loggedUser = getLoggedInUser();

        if (loggedUser == null) {
            return Map.of("success", false, "message", "Unauthorized ❌");
        }

        boolean isAdmin = "ADMIN".equals(loggedUser.getRole());
        boolean hasPermission = loggedUser.isDeleteUser();

        if (!isAdmin && !hasPermission) {
            return Map.of("success", false, "message", "Permission denied ❌");
        }

        // ✅ STEP 1: FETCH USER FIRST
        User userToDelete = userService.findById(id);

        if (userToDelete == null) {
            return Map.of("success", false, "message", "User not found ❌");
        }

        // ✅ STEP 2: LOG BEFORE DELETE
        activityLogService.addLog(
                loggedUser.getEmail(),
                "Deleted user: " + userToDelete.getUsername()
        );

        // ✅ STEP 3: NOTIFICATION BEFORE DELETE
        notificationService.addNotification(
                loggedUser.getEmail(),
                "User deleted: " + userToDelete.getUsername()
        );

        // ✅ STEP 4: DELETE USER
        userService.deleteUser(id);

        return Map.of("success", true, "message", "User deleted ✅");
    }
    // ================= UPDATE USER =================
    @PutMapping("/update-user/{id}")
    public Map<String, Object> updateUser(@PathVariable Long id, @RequestBody User req) {

        User loggedUser = getLoggedInUser();

        if (loggedUser == null) {
            return Map.of("success", false, "message", "Unauthorized ❌");
        }

        boolean isAdmin = "ADMIN".equals(loggedUser.getRole());
        boolean isSelf = loggedUser.getId().equals(id);

        if(loggedUser == null || (!isAdmin && !isSelf && !loggedUser.isUpdateUser())){
            return Map.of("success", false, "message", "Permission denied ❌");
        }

        // ✅ This line does everything (including role)
        userService.updateUser(id, req);
        activityLogService.addLog(loggedUser.getEmail(), "Updated user ID: " + id);

        return Map.of("success", true, "message", "User updated");
    }

    @PutMapping("/permissions/{id}")
    public Map<String, Object> updatePermissions(@PathVariable Long id, @RequestBody User req) {

        User loggedUser = getLoggedInUser();

        if(loggedUser == null || !"ADMIN".equals(loggedUser.getRole())){
            return Map.of("success", false, "message", "Only admin allowed ❌");
        }

        User user = userService.findById(id);

        if (user == null) {
            return Map.of("success", false, "message", "User not found");
        }

        user.setAddUser(req.isAddUser());
        user.setDeleteUser(req.isDeleteUser());
        user.setUpdateUser(req.isUpdateUser());
        user.setChat(req.isChat());
        user.setLogs(req.isLogs());

        userService.save(user);

        return Map.of("success", true, "message", "Permissions updated");
    }
    // ================= UPDATE PROFILE =================
    @PutMapping("/update-profile")
    public Map<String, Object> updateProfile(@RequestBody Map<String, String> req) {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth.getName(); // logged in user

        User user = userService.findByEmail(email);

        if (user == null) {
            return Map.of("success", false, "message", "User not found");
        }

        String username = req.get("username");
        String photo = req.get("photo");

        if (username != null && !username.trim().isEmpty()) {
            user.setUsername(username.trim());
        }

        if (photo != null && !photo.isEmpty()) {
            user.setPhoto(photo);
        }

        userService.save(user);

        user.setPassword(null); // hide password

        return Map.of(
                "success", true,
                "message", "Profile updated",
                "user", user
        );
    }

    // ================= CHANGE USER PASSWORD =================
    @PutMapping("/change-user-password/{id}")
    public Map<String, Object> changeUserPassword(
            @PathVariable Long id,
            @RequestBody Map<String, String> req) {

        User loggedUser = getLoggedInUser();

        if (loggedUser == null) {
            return Map.of("success", false, "message", "Unauthorized ❌");
        }

        User user = userService.findById(id);

        if (user == null) {
            return Map.of("success", false, "message", "User not found ❌");
        }

        String currentPassword = req.get("currentPassword");
        String newPassword = req.get("newPassword");

        if (currentPassword == null || newPassword == null) {
            return Map.of("success", false, "message", "All fields required ❌");
        }

        currentPassword = currentPassword.trim();
        newPassword = newPassword.trim();

        // 🔐 CURRENT PASSWORD CHECK (sirf jab khud ka password change kare)
        boolean isSelf = loggedUser.getId().equals(id);

        if (isSelf) {
            if (!encoder.matches(currentPassword, loggedUser.getPassword())) {
                return Map.of("success", false, "message", "Current password incorrect ❌");
            }
        }

        // 🔐 PERMISSION CHECK
        boolean isAdmin = "ADMIN".equals(loggedUser.getRole());
        boolean hasPermission = loggedUser.isUpdateUser(); // ya tum changePassword field use kar sakte ho

        if (!isAdmin && !hasPermission && !isSelf) {
            return Map.of("success", false, "message", "No permission ❌");
        }

        // ✅ UPDATE PASSWORD
        user.setPassword(encoder.encode(newPassword));
        userService.save(user);

        return Map.of("success", true, "message", "Password updated ✅");
    }
    // ================= LOGIN =================
    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> req) {

        String input = req.get("username");
        String password = req.get("password");

        if (input == null || password == null) {
            return Map.of("success", false, "message", "Username and password required");
        }

        input = input.trim();
        password = password.trim();

        User user = input.contains("@")
                ? userService.findByEmail(input)
                : userService.findByUsername(input);

        if (user == null) {
            return Map.of("success", false, "message", "User not found ❌");
        }

        if (!encoder.matches(password, user.getPassword())) {
            return Map.of("success", false, "message", "Invalid password ❌");
        }

        user.setStatus(Status.ACTIVE);
        user.setOnline(true);
        user.setLastActive(java.time.LocalDateTime.now());

        userService.save(user);
        activityLogService.addLog(user.getEmail(), "User Logged In");
        notificationService.addNotification(user.getEmail(), "You logged in");

        String token = jwtUtil.generateToken(user.getEmail(), user.getRole());

        user.setPassword(null);

        return Map.of(
                "success", true,
                "token", token,
                "user", user
        );
    }
    // ================= SEND OTP =================
    @PostMapping("/send-otp")
    public Map<String, Object> sendOtp(@RequestBody Map<String, String> req) {

        String email = req.get("email");
        String username = req.get("username");

        if (email == null || username == null) {
            return Map.of("success", false, "message", "Email and Username required");
        }

        if (userService.findByEmail(email.trim().toLowerCase()) != null) {
            return Map.of("success", false, "message", "Email already registered");
        }

        if (userService.findByUsername(username) != null) {
            return Map.of("success", false, "message", "Username already taken");
        }

        User tempUser = new User();
        tempUser.setEmail(email);
        tempUser.setUsername(username);

        userService.createOtpToken(tempUser);

        return Map.of("success", true, "message", "OTP sent");
    }

    // ================= REGISTER =================
    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody Map<String, String> req) {

        String email = req.get("email");
        String otp = req.get("otp");
        String username = req.get("username");
        String role = req.get("role");

        email = email != null ? email.trim().toLowerCase() : null;
        otp = otp != null ? otp.trim() : null;
        username = username != null ? username.trim() : null;
        role = role != null ? role.trim().toUpperCase() : null;

        if (email == null || otp == null) {
            return Map.of("success", false, "message", "Email and OTP required");
        }

        boolean validOtp = userService.verifyOtp(email, otp);

        if (!validOtp) {
            return Map.of("success", false, "message", "Invalid or expired OTP");
        }

        String rawPassword = Utils.generatePassword();

        User user = new User();
        user.setEmail(email);
        user.setUsername(username);
        user.setPassword(encoder.encode(rawPassword));

        if (!"ADMIN".equals(role) && !"MANAGER".equals(role) && !"USER".equals(role)) {
            return Map.of("success", false, "message", "Invalid role");
        }

        user.setRole(role);

        User saved = userService.register(user);

        String token = userService.createPasswordResetToken(saved);

        String link = "http://localhost:5500/reset.html?token=" + token;

        emailService.sendRegistrationEmail(
                saved.getEmail(),
                saved.getUsername(),

                rawPassword,
                link
        );
        return Map.of(
                "success", true,
                "message", "User registered successfully",
                "password", rawPassword
        );
    }

    // ================= FORGOT PASSWORD =================
    @PostMapping("/forgot-password")
    public Map<String, Object> forgotPassword(@RequestBody Map<String, String> req) {

        String email = req.get("email");

        if (email == null || email.trim().isEmpty()) {
            return Map.of("success", false, "message", "Email required ❌");
        }

        email = email.trim().toLowerCase();

        User user = userService.findByEmail(email);

        if (user == null) {
            return Map.of("success", false, "message", "User not found ❌");
        }

        // ✅ GENERATE TOKEN
        String token = userService.createPasswordResetToken(user);

        // ✅ LINK (IMPORTANT 🔥)
        String link = "http://localhost:63342/adminpanel/static/reset.html?token=" + token;

        // ✅ SEND EMAIL (FIXED)
        emailService.sendPasswordResetEmail(
                user.getEmail(),
                link
        );

        return Map.of(
                "success", true,
                "message", "Reset link sent to email 📩"
        );
    }
    // ================= SET PASSWORD =================
    @PostMapping("/setup-password")
    public Map<String, Object> setupPassword(@RequestBody Map<String, String> req) {

        String token = req.get("token");
        String password = req.get("password");

        if (token == null || password == null) {
            return Map.of("success", false, "message", "Token and password required");
        }

        boolean success = userService.setPassword(token, password);

        return success
                ? Map.of("success", true, "message", "Password set successfully")
                : Map.of("success", false, "message", "Invalid or expired token");
    }

    @PostMapping("/ping-user")
    public ResponseEntity<?> pingUser(@RequestBody Map<String, String> req) {

        String identifier = req.get("username");

        if (identifier == null) {
            identifier = req.get("email");
        }

        User user = userService.findByUsername(identifier);

        if (user == null) {
            user = userService.findByEmail(identifier);
        }

        if (user != null) {

            // ✅ ONLY update activity time
            user.setLastActive(LocalDateTime.now());

            // ✅ ONLY if user was offline → make online
            if (!user.isOnline()) {
                user.setOnline(true);
                user.setStatus(Status.ACTIVE);
            }

            userService.save(user);
        }

        return ResponseEntity.ok().build();
    }
    // ================= LOGOUT =================
    @PutMapping("/logout")
    public Map<String, Object> logout() {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth.getName();

        User user = userService.findByEmail(email);

        if(user != null){
            user.setStatus(Status.INACTIVE);
            user.setOnline(false);
            user.setLastActive(java.time.LocalDateTime.now());

            userService.save(user);
            activityLogService.addLog(user.getEmail(), "User Logged Out");
        }

        return Map.of("success", true, "message", "Logged out");
    }

}
