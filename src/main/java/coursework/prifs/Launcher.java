package coursework.prifs;

import coursework.prifs.model.User;
import utils.ServiceMenuControls;
import utils.UserMenuControls;

import java.util.ArrayList;
import java.util.Scanner;

public class Launcher {
    public static void main(String[] args) {
        // Application.launch(HelloApplication.class, args);

        Scanner scanner = new Scanner(System.in);
        var command = "";
        var userList = new ArrayList<User>();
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
                    UserMenuControls.generateUserMenu(scanner, userList);
                }
                break;
                case "srv": {
                    ServiceMenuControls.generateServiceMenu();
                }
                break;
                case "q": {
                    System.out.println("Quit called");
                }
                break;
                default: {
                    System.out.println("?");
                }
            }
        }
    }
}
