package coursework.prifs;

import javafx.application.Application;
import lombok.var;

import java.util.Scanner;

public class Launcher {
    public static void main(String[] args) {
        // Application.launch(HelloApplication.class, args);

        Scanner scanner = new Scanner(System.in);
        var command = "";
        while (!command.equals("q")) {
            System.out.println("""
                    u - work with users
                    srv - work with services
                    m - work with messages
                    q - quit
                    """);
            command = scanner.nextLine();

            switch (command) {
                case "u": {

                }
                break;
                case "srv": {

                }
                break;
                default:
                    System.out.println("?");
            }
        }
    }
}
