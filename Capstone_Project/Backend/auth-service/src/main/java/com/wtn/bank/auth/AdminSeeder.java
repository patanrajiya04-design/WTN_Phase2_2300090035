package com.wtn.bank.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates the first admin login if it does not exist yet. */
@Component
public class AdminSeeder implements CommandLineRunner {

    private final AppUserRepository users;
    private final PasswordEncoder passwords;
    private final String username;
    private final String password;

    public AdminSeeder(AppUserRepository users, PasswordEncoder passwords,
                       @Value("${app.admin.username}") String username,
                       @Value("${app.admin.password}") String password) {
        this.users = users;
        this.passwords = passwords;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(String... args) {
        if (!users.existsByUsername(username)) {
            users.save(new AppUser(username, passwords.encode(password), "ADMIN"));
        }
    }
}
