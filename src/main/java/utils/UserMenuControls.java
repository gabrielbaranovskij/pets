package utils;

import coursework.prifs.model.User;

import java.util.List;
import java.util.Scanner;

public class UserMenuControls {

    public static void generateUserMenu(Scanner scanner, List<User> userList) {
        var cmd = 0;

        while(cmd != 6) {
            System.out.println("""
            1 - create user
            2 - find user
            3 - get all users
            4 - update user
            5 - delete user
            6 - return to primary menu
            """);

            cmd = scanner.nextInt();
            scanner.nextLine();

            switch (cmd) {
                case 1: {
                    System.out.println("Which user? A/C/E/O");
                    var input = scanner.nextLine();
                    if (input.equals("A")) {
                        System.out.println("Please provide information: email;password;");
                        input = scanner.nextLine();
                        System.out.println(input);
                        String[] info = input.split(";");
                        User user = new User(info[0], info[1]);
                    }
                }
            }
        }
    }
}
