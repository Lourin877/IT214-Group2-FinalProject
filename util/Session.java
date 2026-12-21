package util;

import model.User;

public final class Session {
    
    private static User current;
    private Session() { }
    public static void login(User u) { current = u; }
    public static void logout() { current = null; }
    public static User get() { return current; }
    public static boolean isAdmin() { return current != null && current.isAdmin(); }
    
}