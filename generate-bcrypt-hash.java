// Script temporaire pour générer un hash BCrypt
// Compiler avec: javac -cp "path/to/jbcrypt.jar" generate-bcrypt-hash.java
// Exécuter avec: java -cp ".:path/to/jbcrypt.jar" generate-bcrypt-hash

import org.mindrot.jbcrypt.BCrypt;

public class generate-bcrypt-hash {
    public static void main(String[] args) {
        String password = "user123";
        String hash = BCrypt.hashpw(password, BCrypt.gensalt(12));
        System.out.println("Password: " + password);
        System.out.println("BCrypt Hash: " + hash);
    }
}

