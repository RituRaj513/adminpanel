package com.admin.adminpanel.service;

import com.admin.adminpanel.model.Status;
import com.admin.adminpanel.model.User;
import com.admin.adminpanel.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class UserService implements UserDetailsService {

    private final UserRepository repo;
    private final PasswordEncoder encoder;
    private final EmailService emailService;

    // ================= TOKEN STORAGE =================
    private final Map<String, TokenInfo> tokenStorage = new ConcurrentHashMap<>();

    private final Map<String, String> otpStorage = new ConcurrentHashMap<>();

    // 🔥 ADD THIS LINE HERE
    private final Map<String, Long> otpExpiry = new ConcurrentHashMap<>();
    private static final long TOKEN_EXPIRY_MS = 15 * 60 * 1000;

    @Value("${app.frontend.url:http://localhost:5500}")
    private String frontendUrl;

    // ================= FIND =================
    public User findByEmail(String email) {
        return repo.findByEmail(email).orElse(null);
    }

    public User findByUsername(String username) {
        return repo.findByUsername(username).orElse(null);
    }

    public User findById(Long id) {
        return repo.findById(id).orElse(null);
    }


    // ================= LOAD USER =================
    @Override
    public UserDetails loadUserByUsername(String usernameOrEmail) throws UsernameNotFoundException {

        User user = usernameOrEmail.contains("@")
                ? findByEmail(usernameOrEmail)
                : findByUsername(usernameOrEmail);

        if (user == null) {
            throw new UsernameNotFoundException("User not found");
        }

        return org.springframework.security.core.userdetails.User.builder()
                .username(user.getEmail())
                .password(user.getPassword())
                .roles(user.getRole())
                .build();
    }


    // ================= REGISTER =================
    public User register(User user) {

        // ================= VALIDATION =================
        if (user.getEmail() == null || user.getEmail().isBlank()) {
            throw new RuntimeException("Email is required");
        }

        if (user.getUsername() == null || user.getUsername().isBlank()) {
            throw new RuntimeException("Username is required");
        }

        if (repo.existsByEmail(user.getEmail())) {
            throw new RuntimeException("Email already registered");
        }

        if (repo.existsByUsername(user.getUsername())) {
            throw new RuntimeException("Username already taken");
        }


        // ================= PASSWORD =================

        if (user.getPassword() != null && !user.getPassword().startsWith("$2a$")) {
            user.setPassword(encoder.encode(user.getPassword()));
        }

        // ================= ROLE HANDLING =================
        String role = Optional.ofNullable(user.getRole())
                .orElse("USER")
                .trim()
                .toUpperCase();

        if (!role.equals("ADMIN") &&
                !role.equals("MANAGER") &&
                !role.equals("USER")) {
            role = "USER";
        }

        user.setRole(role);
        // ================= STATUS =================
        user.setStatus(Status.INACTIVE);

        // ================= SAVE =================
        User saved = repo.save(user);

        // ================= TOKEN =================
        String token = generateToken(saved.getEmail(), TokenType.SETUP);
        String link = frontendUrl + "/reset.html?token=" + token;

        return saved;
    }

    // ================= LOGIN =================
    public User login(String input, String password) {

        User user = input.contains("@")
                ? findByEmail(input)
                : findByUsername(input);

        if (user == null) return null;

        if (!encoder.matches(password, user.getPassword())) return null;

        // 🔥 IMPORTANT FIX
        user.setStatus(Status.ACTIVE);
        user.setOnline(true);
        user.setLastActive(LocalDateTime.now());

        repo.save(user);

        return user;
    }
    // ================= PASSWORD RESET =================
    public String createPasswordResetToken(User user) {

        String token = generateToken(user.getEmail(), TokenType.RESET);

        user.setResetToken(token);
        repo.save(user);

        return token; // ❌ email send mat karo yaha
    }
    // ================= OTP =================
    public String createOtpToken(User user) {

        String email = user.getEmail().trim().toLowerCase();

        String otp = String.format("%06d", new Random().nextInt(999999));

        otpStorage.remove(email);
        otpExpiry.remove(email);
        otpStorage.put(email, otp);
        otpExpiry.put(email, System.currentTimeMillis() + 5 * 60 * 1000);

        emailService.sendOtpEmail(
                email,
                user.getUsername(),
                otp
        );

        return otp;
    }

    public boolean verifyOtp(String email, String otp) {

        if (email == null || otp == null) return false;

        email = email.trim().toLowerCase();
        otp = otp.trim();

        String savedOtp = otpStorage.get(email);
        Long expiryTime = otpExpiry.get(email);

        System.out.println("VERIFY EMAIL: " + email);
        System.out.println("ENTERED OTP: " + otp);
        System.out.println("STORED OTP: " + savedOtp);

        if (savedOtp == null || expiryTime == null) return false;

        if (System.currentTimeMillis() > expiryTime) {
            otpStorage.remove(email);
            otpExpiry.remove(email);
            return false;
        }

        return savedOtp.equals(otp);
    }
    @Scheduled(fixedRate = 60 * 1000)
    public void cleanExpiredOtp() {

        long now = System.currentTimeMillis();

        otpExpiry.entrySet().removeIf(entry -> {
            boolean expired = entry.getValue() < now;
            if (expired) {
                otpStorage.remove(entry.getKey());
            }
            return expired;
        });
    }
    // ================= VERIFY TOKEN =================
    public String verifyToken(String token, TokenType type) {

        TokenInfo info = tokenStorage.get(token);

        if (info == null) return null;
        if (info.type != type) return null;

        if (System.currentTimeMillis() > info.expiry) {
            tokenStorage.remove(token);
            return null;
        }

        return info.email;
    }
    // ================= SET PASSWORD =================
    public boolean setPassword(String token, String newPassword) {

        String email = verifyToken(token, TokenType.RESET);

        if (email == null) return false;

        User user = findByEmail(email);
        if (user == null) return false;

        user.setPassword(encoder.encode(newPassword));

        repo.save(user); // ✅ UPDATE IN MYSQL

        tokenStorage.remove(token);

        return true;
    }
    public User adminAddUser(User user) {

        if (user.getEmail() == null || user.getEmail().isBlank()) {
            throw new RuntimeException("Email required");
        }

        if (repo.existsByEmail(user.getEmail())) {
            throw new RuntimeException("Email already exists");
        }

        String rawPassword = UUID.randomUUID().toString().substring(0, 8);

        user.setPassword(encoder.encode(rawPassword));
        user.setStatus(Status.INACTIVE);

        if (user.getRole() == null) {
            user.setRole("USER");
        }

        User saved = repo.save(user);

        try {
            String token = generateToken(saved.getEmail(), TokenType.SETUP);
            String link = frontendUrl + "/reset.html?token=" + token;

            emailService.sendRegistrationEmail(
                    saved.getEmail(),
                    saved.getUsername(),
                    rawPassword,
                    link
            );
        } catch (Exception e) {
            e.printStackTrace();
        }

        return saved;
    }

    // ================= SAVE =================
    public User save(User user) {
        user.setUpdatedAt(LocalDateTime.now());
        return repo.save(user);
    }

    public List<User> getAllUsers() {
        List<User> users = repo.findAll();

        System.out.println("TOTAL USERS: " + users.size());
        users.forEach(u ->
                System.out.println(u.getEmail() + " | " + u.getStatus())
        );

        return users;
    }
    public boolean deleteLog(Long id) {

        if (repo.existsById(id)) {
            repo.deleteById(id);
            return true;
        }

        return false;
    }
    // ================= CLEANUP =================
    @Scheduled(fixedRate = 5 * 60 * 1000)
    private void cleanupTokens() {
        long now = System.currentTimeMillis();
        tokenStorage.entrySet().removeIf(entry -> entry.getValue().expiry < now);
    }

    // ================= AUTO INACTIVE USERS =================
    @Scheduled(fixedRate = 30000) // every 30 sec
    public void updateInactiveUsers() {

        List<User> users = repo.findAll();

        for (User u : users) {

            if (u.getLastActive() != null) {

                boolean inactive = u.getLastActive()
                        .isBefore(LocalDateTime.now().minusSeconds(60)); // 🔥 60 sec

                if (inactive) {
                    u.setStatus(Status.INACTIVE);
                    u.setOnline(false);
                }
            }
        }

        repo.saveAll(users);
    }
    // ================= DELETE USER =================
    public User deleteUser(Long id){

        User user = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        repo.delete(user);

        return user;
    }

    // ================= UPDATE USER =================
    public void updateUser(Long id, User updatedUser){

        User user = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setUsername(updatedUser.getUsername());
        user.setEmail(updatedUser.getEmail());
        user.setRole(updatedUser.getRole());

        String role = updatedUser.getRole();

        // 🔥 IMPORTANT FIX
        if (role != null && !role.isBlank()) {

            role = role.trim().toUpperCase();

            if (!role.equals("ADMIN") &&
                    !role.equals("MANAGER") &&
                    !role.equals("USER")) {
                role = user.getRole(); // invalid role → old role keep
            }

            user.setRole(role);
        }

        repo.save(user);
    }
    // ================= UPDATE PERMISSIONS =================
    public User updatePermissions(Long id, User req) {

        User user = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setAddUser(req.isAddUser());
        user.setDeleteUser(req.isDeleteUser());
        user.setUpdateUser(req.isUpdateUser());

        user.setUpdatedAt(LocalDateTime.now());

        return repo.save(user);
    }
    // ================= TOKEN =================
    private String generateToken(String email, TokenType type) {
        return generateToken(email, type, null);
    }

    private String generateToken(String email, TokenType type, String value) {

        String token = (value != null) ? value : UUID.randomUUID().toString();

        tokenStorage.put(token,
                new TokenInfo(email, System.currentTimeMillis() + TOKEN_EXPIRY_MS, type));

        return token;
    }


    // ================= ENUM =================
    public enum TokenType {
        SETUP, RESET, OTP
    }


    private static class TokenInfo {
        String email;
        long expiry;
        TokenType type;

        TokenInfo(String email, long expiry, TokenType type) {
            this.email = email;
            this.expiry = expiry;
            this.type = type;
        }
    }
    public long countUsers() {
        return repo.count();
    }

    public long countActiveUsers() {

        LocalDateTime now = LocalDateTime.now();


        LocalDateTime threshold = now.minusMinutes(2);

        return repo.countByLastActiveAfter(threshold);
    }
}