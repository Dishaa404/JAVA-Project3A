package com.hotel.ui;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

public class ConsoleHelper {
    private final Scanner scanner;

    public ConsoleHelper(Scanner scanner) {
        this.scanner = scanner;
    }

    public void header(String title) {
        System.out.println("\n============================================================");
        System.out.println("  " + title);
        System.out.println("============================================================");
    }

    public String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    public String readRequired(String prompt) {
        while (true) {
            String val = readLine(prompt);
            if (!val.isBlank()) return val;
            System.out.println("  [!] Input cannot be empty.");
        }
    }

    public int readInt(String prompt) {
        while (true) {
            try {
                return Integer.parseInt(readLine(prompt));
            } catch (NumberFormatException e) {
                System.out.println("  [!] Please enter a valid integer.");
            }
        }
    }

    public double readDouble(String prompt) {
        while (true) {
            try {
                double value = Double.parseDouble(readLine(prompt));
                if (Double.isFinite(value)) return value;
                System.out.println("  [!] Please enter a valid number.");
            } catch (NumberFormatException e) {
                System.out.println("  [!] Please enter a valid number.");
            }
        }
    }

    public LocalDate readDate(String prompt) {
        while (true) {
            try {
                return LocalDate.parse(readLine(prompt + " (YYYY-MM-DD): "));
            } catch (DateTimeParseException e) {
                System.out.println("  [!] Invalid date format. Use YYYY-MM-DD.");
            }
        }
    }

    public <E extends Enum<E>> E readEnum(String prompt, Class<E> enumClass, boolean allowBlank) {
        E[] constants = enumClass.getEnumConstants();
        System.out.println("  Options:");
        for (int i = 0; i < constants.length; i++) {
            System.out.printf("    %d. %s%n", i + 1, constants[i].name());
        }
        while (true) {
            String raw = readLine(prompt);
            if (allowBlank && raw.isBlank()) return null;
            try {
                int idx = Integer.parseInt(raw) - 1;
                if (idx >= 0 && idx < constants.length) {
                    return constants[idx];
                }
            } catch (NumberFormatException ignored) {
                for (E c : constants) {
                    if (c.name().equalsIgnoreCase(raw)) return c;
                }
            }
            System.out.println("  [!] Invalid selection.");
        }
    }
}
