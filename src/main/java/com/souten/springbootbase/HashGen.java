import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class HashGen {
    public static void main(String[] args) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        if (args.length > 0) {
            for (String arg : args) {
                System.out.println(arg + " => " + encoder.encode(arg));
            }
        } else {
            System.out.println("test123 => " + encoder.encode("test123"));
            System.out.println("admin123 => " + encoder.encode("admin123"));
        }
    }
}
