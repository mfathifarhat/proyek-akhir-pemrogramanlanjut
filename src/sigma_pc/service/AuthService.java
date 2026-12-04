package sigma_pc.service;

import java.util.HashMap;
import java.util.Map;
import sigma_pc.exception.AccessDeniedException;
import sigma_pc.model.User;

public class AuthService {
    private final Map<String, User> users = new HashMap<>();

    public void register(User user) {
        users.put(user.getUsername(), user);
    }

    public User login(String username, String password) {
        User user = users.get(username == null ? "" : username.trim());
        if (user == null || !user.checkPassword(password)) {
            throw new AccessDeniedException("Username atau password salah");
        }
        return user;
    }
}
